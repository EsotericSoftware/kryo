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

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/** A stack overflow must not break Kryo for the rest of the JVM. Work done for the first time while it unwinds, like initializing
 * a class or linking a call site, can fail for good, so each case runs in a new JVM. */
class StackOverflowTest {
	@Test
	void testWrite () throws Exception {
		assertEquals("KryoException: A StackOverflow occurred.", run("write"));
	}

	@Test
	void testRead () throws Exception {
		assertEquals("KryoException: java.lang.StackOverflowError", run("read"));
	}

	@Test
	void testCopy () throws Exception {
		// Generated code rethrows errors when copying, so the StackOverflowError isn't wrapped with code generation.
		String error = run("copy");
		assertTrue(error.equals("KryoException: java.lang.StackOverflowError") || error.equals("StackOverflowError: null"), error);
	}

	/** Returns the error of the case. Fails if a later, unrelated error isn't the expected KryoException. */
	private String run (String scenario) throws Exception {
		ProcessBuilder builder = new ProcessBuilder(System.getProperty("java.home") + File.separator + "bin" + File.separator + "java",
			"-Xss1m", "-cp", System.getProperty("java.class.path"), Scenario.class.getName(), scenario);
		builder.redirectErrorStream(true);
		Process process = builder.start();
		List<String> lines = new ArrayList<>();
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), "UTF-8"))) {
			for (String line; (line = reader.readLine()) != null;)
				if (line.startsWith("error: ") || line.startsWith("later: ")) lines.add(line);
		}
		assertEquals(0, process.waitFor(), lines.toString());
		assertEquals(2, lines.size(), lines.toString());
		assertEquals("later: KryoException: Class is not registered: java.util.ArrayList", lines.get(1));
		return lines.get(0).substring("error: ".length());
	}

	static class Scenario {
		public static void main (String[] args) throws Exception {
			Kryo kryo = new Kryo();
			kryo.setRegistrationRequired(false);
			try {
				if (args[0].equals("write")) {
					Node node = new Node();
					node.next = node;
					kryo.writeObject(new Output(1024, -1), node);
				} else if (args[0].equals("copy")) {
					kryo.setCopyReferences(false);
					Node node = new Node();
					node.next = node;
					kryo.copy(node);
				} else {
					// Write a long chain on a thread with a large stack, then read it with the default stack.
					Output output = new Output(1024, -1);
					Thread thread = new Thread(null, () -> {
						Node head = new Node(), node = head;
						for (int i = 0; i < 200000; i++)
							node = node.next = new Node();
						Kryo writer = new Kryo();
						writer.setRegistrationRequired(false);
						writer.writeObject(output, head);
					}, "writer", 1L << 30);
					thread.start();
					thread.join();
					kryo.readObject(new Input(output.toBytes()), Node.class);
				}
				System.out.println("error: none");
			} catch (Throwable ex) {
				System.out.println("error: " + summary(ex));
			}

			// An unrelated error afterward must not fail because of the stack overflow.
			Kryo other = new Kryo();
			other.register(Holder.class);
			Holder holder = new Holder();
			holder.value = new ArrayList();
			try {
				other.writeObject(new Output(64, -1), holder);
				System.out.println("later: none");
			} catch (Throwable ex) {
				Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
				System.out.println("later: " + ex.getClass().getSimpleName() + ": " + cause.getMessage().split("\n")[0].trim());
			}
		}

		static String summary (Throwable ex) {
			String message = String.valueOf(ex.getMessage()).split("\n")[0];
			int end = message.indexOf(" The most likely cause");
			return ex.getClass().getSimpleName() + ": " + (end != -1 ? message.substring(0, end) : message);
		}
	}

	public static class Node {
		public Node next;
	}

	public static class Holder {
		public Object value;
	}
}
