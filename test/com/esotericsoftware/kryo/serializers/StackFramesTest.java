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

package com.esotericsoftware.kryo.serializers;

import static org.junit.jupiter.api.Assertions.*;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.Serializer;
import com.esotericsoftware.kryo.SerializerFactory;
import com.esotericsoftware.kryo.SerializerFactory.FieldSerializerFactory;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;

import org.junit.jupiter.api.Test;

/** Each stack frame per nested object makes the deepest object graph that fits on the stack smaller. If a frame can't be avoided,
 * increase the number here. */
class StackFramesTest {
	@Test
	void testFieldSerializer () {
		for (boolean codeGeneration : new boolean[] {false, true}) {
			FieldSerializerFactory factory = new FieldSerializerFactory();
			factory.getConfig().setCodeGeneration(codeGeneration);
			assertFramesPerObject(4, factory);
		}
	}

	/** Compares two depths, so the frames of the test and of the outermost call don't count. */
	private static void assertFramesPerObject (int expected, SerializerFactory factory) {
		int[] shallow = frames(factory, 1), deep = frames(factory, 11);
		assertEquals(expected, (deep[0] - shallow[0]) / 10f, "write");
		assertEquals(expected, (deep[1] - shallow[1]) / 10f, "read");
	}

	/** Returns the number of stack frames when a leaf nested in the specified number of objects is written and read. */
	private static int[] frames (SerializerFactory factory, int depth) {
		int[] frames = new int[2];
		Kryo kryo = new Kryo();
		kryo.setDefaultSerializer(factory);
		kryo.register(Node.class);
		kryo.register(Leaf.class, new Serializer<Leaf>() {
			public void write (Kryo kryo, Output output, Leaf leaf) {
				frames[0] = new Throwable().getStackTrace().length;
			}

			public Leaf read (Kryo kryo, Input input, Class<? extends Leaf> type) {
				frames[1] = new Throwable().getStackTrace().length;
				return new Leaf();
			}
		});
		Object object = new Leaf();
		for (int i = 0; i < depth; i++) {
			Node node = new Node();
			node.next = object;
			object = node;
		}
		Output output = new Output(1024);
		kryo.writeObject(output, object);
		kryo.readObject(new Input(output.toBytes()), Node.class);
		return frames;
	}

	static public class Node {
		public Object next;
	}

	static public class Leaf {
	}
}
