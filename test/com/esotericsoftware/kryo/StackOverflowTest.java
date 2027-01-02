/* Copyright (c) 2008-2026, Nathan Sweet
 * All rights reserved.
 * 
 * Redistribution and use in source and binary forms, with or without modification, are permitted provided that the following
 * conditions are met:
 * 
 * - Redistributions of source code must retain the above copyright notice, this list of conditions and the following disclaimer.
 * - Redistributions in binary form must reproduce the above copyright notice, this list of conditions and the following
 * disclaimer in the documentation and/or other materials provided with the distribution.
 * - Neither the name of Esoteric Software nor the names of its contributors may be used to endorse or promote products derived
 * from this software without specific prior written permission.
 * 
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING,
 * BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT
 * SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
 * DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING
 * NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE. */

package com.esotericsoftware.kryo;

import static org.junit.jupiter.api.Assertions.*;

import com.esotericsoftware.kryo.io.Output;

import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

class StackOverflowTest {
	@Test
	void testLaterErrorAfterStackOverflow () throws Exception {
		// A new class loader, so Kryo's call sites are not yet linked by other tests.
		URL kryo = Kryo.class.getProtectionDomain().getCodeSource().getLocation();
		URL test = StackOverflowTest.class.getProtectionDomain().getCodeSource().getLocation();
		try (URLClassLoader loader = new URLClassLoader(new URL[] {kryo, test}, ClassLoader.getPlatformClassLoader())) {
			Supplier<String> scenario = (Supplier)loader.loadClass(Scenario.class.getName()).getConstructor().newInstance();
			assertEquals("KryoException, KryoException", scenario.get());
		}
	}

	public static class Scenario implements Supplier<String> {
		public String get () {
			Kryo kryo = new Kryo();
			kryo.setRegistrationRequired(false);
			kryo.setMaxDepth(Integer.MAX_VALUE);
			Node node = new Node();
			node.next = node;
			String first, later;
			try {
				kryo.writeObject(new Output(1024, -1), node);
				first = "none";
			} catch (Throwable ex) {
				first = ex.getClass().getSimpleName();
			}
			kryo.setRegistrationRequired(true);
			kryo.register(Node.class);
			node.next = null;
			node.value = new ArrayList();
			try {
				kryo.writeObject(new Output(1024, -1), node);
				later = "none";
			} catch (Throwable ex) {
				later = ex.getClass().getSimpleName();
			}
			return first + ", " + later;
		}
	}

	public static class Node {
		public Node next;
		public Object value;
	}
}
