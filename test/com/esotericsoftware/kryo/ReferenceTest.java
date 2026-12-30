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
import com.esotericsoftware.kryo.serializers.DefaultSerializers.AtomicReferenceSerializer;
import com.esotericsoftware.kryo.serializers.JavaSerializer;
import com.esotericsoftware.kryo.serializers.MapSerializer;
import com.esotericsoftware.kryo.util.IntArray;
import com.esotericsoftware.kryo.util.MapReferenceResolver;

import java.io.Serializable;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

class ReferenceTest extends KryoTestCase {
	public static class Ordering {
		public String order;
	}

	public static class Stuff extends TreeMap {
		public Ordering ordering;

		public Stuff (Ordering ordering) {
			this.ordering = ordering;
		}
	}

	@Test
	void testChildObjectBeforeReference () {
		Ordering ordering = new Ordering();
		ordering.order = "assbackwards";
		Stuff stuff = new Stuff(ordering);
		stuff.put("key", "value");
		stuff.put("something", 456);
		stuff.put("self", stuff);

		Kryo kryo = new Kryo();
		kryo.setRegistrationRequired(false);
		kryo.setReferences(true);
		kryo.addDefaultSerializer(Stuff.class, new MapSerializer<Stuff>() {
			protected void writeHeader (Kryo kryo, Output output, Stuff map) {
				kryo.writeObjectOrNull(output, map.ordering, Ordering.class);
			}

			protected Stuff create (Kryo kryo, Input input, Class<? extends Stuff> type, int size) {
				Ordering ordering = kryo.readObjectOrNull(input, Ordering.class);
				return new Stuff(ordering);
			}
		});

		Output output = new Output(512, -1);
		kryo.writeObject(output, stuff);

		Input input = new Input(output.getBuffer(), 0, output.position());
		Stuff stuff2 = kryo.readObject(input, Stuff.class);

		assertEquals(stuff.ordering.order, stuff2.ordering.order);
		assertEquals(stuff.get("key"), stuff2.get("key"));
		assertEquals(stuff.get("something"), stuff2.get("something"));
		assertSame(stuff.get("self"), stuff);
		assertSame(stuff2.get("self"), stuff2);
	}

	@Test
	void testReadingNestedObjectsFirst () {
		ArrayList list = new ArrayList();
		list.add("1");
		list.add("1");
		list.add("2");
		list.add("1");
		list.add("1");
		ArrayListHolder subList = new ArrayListHolder(list);

		kryo.setRegistrationRequired(false);
		kryo.register(ArrayList.class);
		kryo.register(ArrayListHolder.class);

		roundTrip(15, subList);
	}

	@Test
	void testReadInvalidReference() {
		kryo.setReferences(true);
		kryo.register(Ordering.class);
		final Input input = new Input(new byte[]{3});
		try {
			kryo.readObject(input, Ordering.class);
		} catch (KryoException ex) {
			assertTrue(ex.getMessage().contains("Unable to resolve reference"));
			return;
		}
		fail("Exception was expected");
	}

	// A serializer that throws leaves the reference ID reserved for its object on the stack, and reset doesn't clear the stack, so
	// every failed read by a reused Kryo, eg from a pool, adds to it.
	@Test
	void testReferenceIdsAfterFailedRead () {
		kryo.setReferences(true);
		kryo.register(Ordering.class, new FailingSerializer());
		for (int i = 0; i < 3; i++)
			assertThrows(KryoException.class, () -> kryo.readObject(new Input(new byte[] {Kryo.NOT_NULL}), Ordering.class));
		// The ID reserved next is the only one on the stack.
		assertEquals(1, kryo.readReferenceOrNull(new Input(new byte[] {Kryo.NOT_NULL}), Ordering.class, false));
	}

	static class FailingSerializer extends Serializer<Ordering> {
		public void write (Kryo kryo, Output output, Ordering object) {
		}

		public Ordering read (Kryo kryo, Input input, Class<? extends Ordering> type) {
			throw new KryoException("Read failed.");
		}
	}

	// A serializer that references a provisional object and returns another one, like the serializers for immutable collections:
	// later references resolve to the returned object, reading and copying.
	@Test
	void testReferenceToReturnedObject () {
		kryo.setReferences(true);
		kryo.register(Object[].class);
		kryo.register(Wrapper.class, new Serializer<Wrapper>() {
			public void write (Kryo kryo, Output output, Wrapper wrapper) {
				output.writeString(wrapper.value);
			}

			public Wrapper read (Kryo kryo, Input input, Class<? extends Wrapper> type) {
				kryo.reference(new Wrapper("provisional"));
				return new Wrapper(input.readString());
			}

			public Wrapper copy (Kryo kryo, Wrapper original) {
				kryo.reference(new Wrapper("provisional"));
				return new Wrapper(original.value);
			}
		});
		Wrapper wrapper = new Wrapper("value");
		Object[] array = {wrapper, wrapper};
		Output output = new Output(64);
		kryo.writeClassAndObject(output, array);
		Object[] read = (Object[])kryo.readClassAndObject(new Input(output.toBytes()));
		assertEquals("value", ((Wrapper)read[1]).value);
		assertSame(read[0], read[1]);
		Object[] copy = kryo.copy(array);
		assertEquals("value", ((Wrapper)copy[1]).value);
		assertSame(copy[0], copy[1]);
	}

	// With copy references, a serializer's copy must not return null for an object, like before copying referenced the returned
	// copy. Without copy references, the null is returned like before.
	@Test
	void testCopyReturningNull () {
		kryo.register(Wrapper.class, new Serializer<Wrapper>() {
			public void write (Kryo kryo, Output output, Wrapper wrapper) {
			}

			public Wrapper read (Kryo kryo, Input input, Class<? extends Wrapper> type) {
				return null;
			}

			public Wrapper copy (Kryo kryo, Wrapper original) {
				return null;
			}
		});
		IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> kryo.copy(new Wrapper("value")));
		assertEquals("object cannot be null.", ex.getMessage());

		kryo.setCopyReferences(false);
		assertNull(kryo.copy(new Wrapper("value")));
	}

	public static class Wrapper {
		final String value;

		Wrapper (String value) {
			this.value = value;
		}
	}

	/** A serializer returning null must not leave its reference ID on the stack, otherwise the ID is later taken by an enclosing
	 * object and a back reference to the null value resolves to that enclosing object. */
	@Test
	void testReferenceToObjectReadAsNull () {
		kryo.setReferences(true);
		assertReferenceToObjectReadAsNull();
	}

	/** A back reference to a value read as null must only look up an ID that was passed to
	 * {@link ReferenceResolver#setReadObject(int, Object)}, as {@link ReferenceResolver#getReadObject(Class, int)} documents. */
	@Test
	void testReferenceToObjectReadAsNullIsSetInResolver () {
		kryo = new Kryo(new SetIdsOnlyReferenceResolver());
		assertReferenceToObjectReadAsNull();
	}

	private void assertReferenceToObjectReadAsNull () {
		kryo.register(Outer.class);
		kryo.register(Inner.class);
		kryo.register(Placeholder.class, new PlaceholderSerializer());

		Outer outer = new Outer();
		outer.inner = new Inner();
		outer.inner.value = Placeholder.INSTANCE;
		outer.value = Placeholder.INSTANCE; // Written as a reference to the first occurrence.

		Outer read = writeAndRead(outer, Outer.class);
		assertNotNull(read.inner);
		assertNull(read.inner.value);
		assertNull(read.value); // Was read.inner.
	}

	private <T> T writeAndRead (T object, Class<T> type) {
		Output output = new Output(512, -1);
		kryo.writeObject(output, object);
		return kryo.readObject(new Input(output.getBuffer(), 0, output.position()), type);
	}

	/** A serializer that reads the objects it contains must reference its own object first, else a reference in the data back to
	 * it is read before the resolver knows it and resolves to null. */
	@Test
	void testReferenceToContainerReadBeforeIt () {
		kryo.setReferences(true);
		kryo.register(AtomicReference.class, new AtomicReferenceSerializer());
		kryo.register(Holder.class);

		AtomicReference<Object> reference = new AtomicReference<>();
		Holder holder = new Holder();
		holder.reference = reference;
		reference.set(holder);

		AtomicReference read = writeAndRead(reference, AtomicReference.class);
		assertSame(read, ((Holder)read.get()).reference);
	}

	/** A serializer that copies the objects it contains must reference its copy first, else a cycle back to it is copied again
	 * and the copies no longer share the object the originals shared. */
	@Test
	void testCopyOfContainerInCycle () {
		kryo.register(AtomicReference.class, new AtomicReferenceSerializer());
		kryo.register(HashMap.class);
		kryo.register(Holder.class);

		AtomicReference<Object> reference = new AtomicReference<>();
		Holder referenceHolder = new Holder();
		referenceHolder.reference = reference;
		reference.set(referenceHolder);
		AtomicReference referenceCopy = kryo.copy(reference);
		assertSame(referenceCopy, ((Holder)referenceCopy.get()).reference);

		Map<String, Object> map = new HashMap<>();
		Holder mapHolder = new Holder();
		mapHolder.map = map;
		map.put("holder", mapHolder);
		Map mapCopy = kryo.copy(map);
		assertSame(mapCopy, ((Holder)mapCopy.get("holder")).map);
	}

	public static class Holder {
		public Map map;
		public AtomicReference reference;
	}

	/** Has a serializer that writes nothing and reads null, eg for a placeholder that should not survive serialization. */
	public static final class Placeholder {
		static final Placeholder INSTANCE = new Placeholder();
	}

	static class PlaceholderSerializer extends Serializer<Placeholder> {
		public void write (Kryo kryo, Output output, Placeholder object) {
		}

		public Placeholder read (Kryo kryo, Input input, Class<? extends Placeholder> type) {
			return null;
		}
	}

	/** Fails when an ID is looked up that was never passed to {@link #setReadObject(int, Object)}. */
	static class SetIdsOnlyReferenceResolver extends MapReferenceResolver {
		private final IntArray setIds = new IntArray();

		public void setReadObject (int id, Object object) {
			setIds.add(id);
			super.setReadObject(id, object);
		}

		public Object getReadObject (Class type, int id) {
			if (!setIds.contains(id)) throw new IllegalStateException("Read object was not set for ID: " + id);
			return super.getReadObject(type, id);
		}

		public void reset () {
			setIds.clear();
			super.reset();
		}
	}

	public static class Inner {
		public Object value;
	}

	public static class Outer {
		public Inner inner; // Fields are sorted by name, so this is read before value.
		public Object value;
	}

	@Test
	void testReferenceWithIncompatibleType () {
		Kryo writer = new Kryo();
		writer.setReferences(true);
		writer.register(ObjectListHolder.class, 100);
		writer.register(ArrayList.class, 101);
		ObjectListHolder holder = new ObjectListHolder();
		holder.a = 424242;
		holder.b = new ArrayList<>();
		holder.b.add(holder.a);
		Output output = new Output(64);
		writer.writeObject(output, holder);
		byte[] bytes = output.toBytes();
		Kryo reader = new Kryo();
		reader.setReferences(true);
		reader.register(StringListHolder.class, 100);
		reader.register(ArrayList.class, 101);
		KryoException ex = assertThrows(KryoException.class, () -> reader.readObject(new Input(bytes), StringListHolder.class));
		assertTrue(ex.getMessage().startsWith("Read reference type is incompatible with the expected type:"), ex.getMessage());
	}
	public static class ObjectListHolder { public Object a; public List<Object> b; }
	public static class StringListHolder { public Object a; public List<String> b; }

	@Test
	void testSameProxyTwice () {
		// A proxy is read as InvocationHandler, so a reference to it must not be rejected for not
		// being assignable to that marker type.
		kryo.setReferences(true);
		kryo.register(ArrayList.class);
		kryo.register(InvocationHandler.class, new JavaSerializer());
		Runnable proxy = (Runnable)Proxy.newProxyInstance(getClass().getClassLoader(), new Class[] {Runnable.class},
			new NameHandler());
		Output output = new Output(256, -1);
		kryo.writeClassAndObject(output, new ArrayList<>(Arrays.asList(proxy, proxy)));
		ArrayList<?> read = (ArrayList<?>)kryo.readClassAndObject(new Input(output.toBytes()));
		assertSame(read.get(0), read.get(1));
	}

	static class NameHandler implements InvocationHandler, Serializable {
		public Object invoke (Object proxy, Method method, Object[] args) {
			return method.getName().equals("toString") ? "name" : null;
		}
	}

	@Test
	void testSharedArraysAsList () {
		// An Arrays.asList list is read into a temporary ArrayList, so a reference to it must not be
		// rejected for not being assignable to the Arrays.asList type.
		kryo.setReferences(true);
		kryo.setRegistrationRequired(false);
		kryo.register(SharedListHolder.class);
		kryo.register(ArrayList.class);
		SharedListHolder holder = new SharedListHolder();
		holder.children = Arrays.asList("a");
		holder.siblings = holder.children;
		Output output = new Output(256, -1);
		kryo.writeObject(output, holder);
		SharedListHolder read = kryo.readObject(new Input(output.toBytes()), SharedListHolder.class);
		assertSame(read.children, read.siblings);
		assertEquals(Arrays.asList("a"), read.children);
	}

	public static class SharedListHolder {
		public List<String> children;
		public List<String> siblings;
	}

	public static class ArrayListHolder {
		private List<Object> parent;

		public ArrayListHolder () {
		}

		public ArrayListHolder (List<Object> parent) {
			this.parent = parent;
		}

		public boolean equals (Object o) {
			if (this == o) return true;
			if (o == null || getClass() != o.getClass()) return false;
			ArrayListHolder that = (ArrayListHolder)o;
			return Objects.equals(parent, that.parent);
		}

		public int hashCode () {
			return Objects.hash(parent);
		}
	}
}
