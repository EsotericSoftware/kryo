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
import com.esotericsoftware.kryo.SerializerFactory.CompatibleFieldSerializerFactory;
import com.esotericsoftware.kryo.SerializerFactory.FieldSerializerFactory;
import com.esotericsoftware.kryo.SerializerFactory.TaggedFieldSerializerFactory;
import com.esotericsoftware.kryo.SerializerFactory.VersionFieldSerializerFactory;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;
import com.esotericsoftware.kryo.serializers.FieldSerializer.FieldSerializerConfig;
import com.esotericsoftware.kryo.serializers.TaggedFieldSerializer.Tag;

import org.junit.jupiter.api.Test;

/** Each stack frame per nested object makes the deepest object graph that fits on the stack smaller. If a frame can't be avoided,
 * increase the number here. */
class StackFramesTest {
	@Test
	void testFieldSerializer () {
		FieldSerializerFactory factory = new FieldSerializerFactory();
		assertFramesPerObject(4, 4, factory, factory.getConfig(), false);
		assertFramesPerObject(4, 4, factory, factory.getConfig(), true);
	}

	@Test
	void testVersionFieldSerializer () {
		VersionFieldSerializerFactory factory = new VersionFieldSerializerFactory();
		assertFramesPerObject(4, 4, factory, factory.getConfig(), false);
		assertFramesPerObject(4, 4, factory, factory.getConfig(), true);
	}

	@Test
	void testTaggedFieldSerializer () {
		TaggedFieldSerializerFactory factory = new TaggedFieldSerializerFactory();
		factory.getConfig().setReadUnknownTagData(false);
		assertFramesPerObject(4, 4, factory, factory.getConfig(), false);
		assertFramesPerObject(4, 4, factory, factory.getConfig(), true);

		factory.getConfig().setReadUnknownTagData(true);
		assertFramesPerObject(4, 5, factory, factory.getConfig(), false);
		assertFramesPerObject(4, 5, factory, factory.getConfig(), true);
	}

	@Test
	void testCompatibleFieldSerializer () {
		CompatibleFieldSerializerFactory factory = new CompatibleFieldSerializerFactory();
		factory.getConfig().setReadUnknownFieldData(false);
		assertFramesPerObject(5, 6, factory, factory.getConfig(), false);
		assertFramesPerObject(4, 4, factory, factory.getConfig(), true);

		factory.getConfig().setReadUnknownFieldData(true);
		assertFramesPerObject(4, 4, factory, factory.getConfig(), false);
		assertFramesPerObject(4, 5, factory, factory.getConfig(), true);
	}

	/** Compares two depths, so the frames of the test and of the outermost call don't count. */
	private static void assertFramesPerObject (int write, int read, SerializerFactory factory, FieldSerializerConfig config,
		boolean codeGeneration) {
		if (codeGeneration && !CachedFields.codeGeneration) return; // Not supported, eg before Java 24 without ASM.
		config.setCodeGeneration(codeGeneration);
		int[] shallow = frames(factory, 1), deep = frames(factory, 11);
		assertEquals(write, (deep[0] - shallow[0]) / 10f, "write");
		assertEquals(read, (deep[1] - shallow[1]) / 10f, "read");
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
		@Tag(1) public Object next;
	}

	static public class Leaf {
	}
}
