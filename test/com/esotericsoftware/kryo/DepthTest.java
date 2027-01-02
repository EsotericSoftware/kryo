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

import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;

import org.junit.jupiter.api.Test;

class DepthTest extends KryoTestCase {
	static class Node<T> {
		Node<T> child;

		public boolean equals (Object obj) {
			return true;
		}
	}

	@Test
	void testDepth () {
		Node<String> current = new Node<>();
		Node<String> root = current;
		for (int i = 0; i < 300; i++) {
			current.child = new Node();
			current = current.child;
		}
		kryo.register(Node.class);
		roundTrip(302, root);
	}

	@Test
	void testDefaultMaxDepth () throws Exception {
		runWithLargeStack( () -> {
			kryo.register(Node.class);
			roundTrip(1001, nodes(1000));

			Output output = new Output(1024, -1);
			KryoException ex = assertThrows(KryoException.class, () -> kryo.writeObject(output, nodes(1001)));
			assertTrue(ex.getMessage().startsWith("Max depth exceeded: 1000."), ex.getMessage());
			assertEquals(0, kryo.getDepth());

			// Deeper data, eg written by Kryo 5, needs a higher limit.
			output.reset();
			kryo.setMaxDepth(Integer.MAX_VALUE);
			kryo.writeObject(output, nodes(1001));
			kryo.setMaxDepth(1000);
			ex = assertThrows(KryoException.class, () -> kryo.readObject(new Input(output.toBytes()), Node.class));
			assertTrue(ex.getMessage().startsWith("Max depth exceeded: 1000."), ex.getMessage());
			kryo.setMaxDepth(1001);
			kryo.readObject(new Input(output.toBytes()), Node.class);
		});
	}

	@Test
	void testMaxDepthLoweredWhileWriting () {
		kryo.register(Object[].class);
		kryo.register(Node.class, new Serializer<Node>() {
			public void write (Kryo kryo, Output output, Node node) {
				kryo.setMaxDepth(1); // Less than the current depth.
				kryo.writeObject(output, new Object[0]);
			}

			public Node read (Kryo kryo, Input input, Class<? extends Node> type) {
				return null;
			}
		});
		KryoException ex = assertThrows(KryoException.class,
			() -> kryo.writeObject(new Output(1024), new Object[] {new Node()}));
		assertTrue(ex.getMessage().startsWith("Max depth exceeded: 1."), ex.getMessage());
	}

	@Test
	void testCircularReference () throws Exception {
		runWithLargeStack( () -> {
			kryo.register(Node.class);
			Node<String> node = new Node<>();
			node.child = node;
			KryoException ex = assertThrows(KryoException.class, () -> kryo.writeObject(new Output(1024, -1), node));
			assertTrue(ex.getMessage().contains("Kryo.setReferences(true)"), ex.getMessage());

			kryo.setReferences(true);
			Output output = new Output(1024, -1);
			kryo.writeObject(output, node);
			Node read = kryo.readObject(new Input(output.toBytes()), Node.class);
			assertSame(read, read.child);
		});
	}

	private static Node<String> nodes (int count) {
		Node<String> root = null;
		for (int i = 0; i < count; i++) {
			Node<String> node = new Node<>();
			node.child = root;
			root = node;
		}
		return root;
	}

	/** So the result doesn't depend on the stack size of the test thread. */
	private static void runWithLargeStack (Runnable runnable) throws Exception {
		Throwable[] thrown = new Throwable[1];
		Thread thread = new Thread(null, runnable, "DepthTest", 16 * 1024 * 1024);
		thread.setUncaughtExceptionHandler( (t, ex) -> thrown[0] = ex);
		thread.start();
		thread.join();
		if (thrown[0] != null) throw new AssertionError(thrown[0]);
	}
}
