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
import static org.junit.jupiter.api.Assumptions.*;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.KryoException;
import com.esotericsoftware.kryo.KryoTestCase;
import com.esotericsoftware.kryo.SerializerFactory.TaggedFieldSerializerFactory;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;
import com.esotericsoftware.kryo.serializers.CompatibleFieldSerializerTest.NameHandler;
import com.esotericsoftware.kryo.serializers.TaggedFieldSerializer.Tag;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.Test;

@SuppressWarnings("synthetic-access")
class TaggedFieldSerializerTest extends KryoTestCase {
	{
		supportsCopy = true;
	}

	// A final field read as null is set with Unsafe like other values, not with reflection, which Java 24+ warns about.
	@Test
	void testNullFinalFieldWithUnsafe () {
		assumeTrue(com.esotericsoftware.kryo.util.Util.unsafe);
		TaggedFieldSerializer.TaggedFieldSerializerConfig config = new TaggedFieldSerializer.TaggedFieldSerializerConfig();
		config.setFieldAccess(FieldSerializer.FieldAccessType.UNSAFE);
		config.setReadUnknownTagData(true);
		TaggedFieldSerializer<FinalField> serializer = new TaggedFieldSerializer<>(kryo, FinalField.class, config);
		kryo.register(FinalField.class, serializer);
		Output output = new Output(64, -1);
		kryo.writeObject(output, new FinalField(null));
		// Reflection can't set the field if it isn't accessible, Unsafe can.
		serializer.getField("value").getField().setAccessible(false);
		FinalField object = kryo.readObject(new Input(output.toBytes()), FinalField.class);
		assertNull(object.value);
	}

	public static class FinalField {
		@Tag(1) public final String value;

		public FinalField () {
			value = "default";
		}

		public FinalField (String value) {
			this.value = value;
		}
	}

	@Test
	void testTaggedRecordMissingPrimitiveComponent () {
		kryo.setDefaultSerializer(TaggedFieldSerializer.class);
		kryo.register(OldPrimitiveRecord.class);
		kryo.register(NewPrimitiveRecord.class);

		Output output = new Output(2048, -1);
		kryo.writeObject(output, new OldPrimitiveRecord(3L));
		NewPrimitiveRecord deserialized = kryo.readObject(new Input(output.toBytes()), NewPrimitiveRecord.class);
		assertEquals(new NewPrimitiveRecord(3L, 0, false), deserialized);
	}

	@Test
	void testDuplicateTags () {
		KryoException ex = assertThrows(KryoException.class, () -> new TaggedFieldSerializer(kryo, DuplicateTags.class));
		assertTrue(ex.getMessage().contains("Duplicate tag 5"), ex.getMessage());
		assertTrue(ex.getMessage().contains("DuplicateTags.a"), ex.getMessage());
		assertTrue(ex.getMessage().contains("DuplicateTags.b"), ex.getMessage());
	}

	@Test
	void testTaggedFieldSerializer () {
		TestClass object1 = new TestClass();
		object1.moo = 2;
		object1.child = new TestClass();
		object1.child.moo = 5;
		object1.other = new AnotherClass();
		object1.other.value = "meow";
		object1.ignored = 32;
		object1.record = new RecordClass("1", 1, 1L, 1d);
		kryo.setDefaultSerializer(TaggedFieldSerializer.class);
		kryo.register(TestClass.class);
		kryo.register(AnotherClass.class);
		kryo.register(RecordClass.class);
		TestClass object2 = roundTrip(77, object1);
		assertEquals(0, object2.ignored);
	}

	@Test
	void testFieldSettingsUnchanged () {
		// Writing and reading the classes of the values must not change the settings of the fields.
		for (boolean chunked : new boolean[] {false, true}) {
			Kryo kryo = new Kryo();
			kryo.setRegistrationRequired(false);
			TaggedFieldSerializer serializer = new TaggedFieldSerializer(kryo, TestClass.class);
			serializer.getTaggedFieldSerializerConfig().setChunkedEncoding(chunked);
			serializer.getTaggedFieldSerializerConfig().setReadUnknownTagData(true);
			serializer.updateFields();
			kryo.register(TestClass.class, serializer);
			TestClass object = new TestClass();
			object.child = new TestClass();
			object.other = new AnotherClass();
			object.other.value = "meow";
			Output output = new Output(1024);
			kryo.writeObject(output, object);
			CompatibleFieldSerializerTest.assertFieldSettings(serializer);
			assertEquals(object, kryo.readObject(new Input(output.toBytes()), TestClass.class));
			CompatibleFieldSerializerTest.assertFieldSettings(serializer);

			// With unknown tag data, the fields are read without the generated code.
			serializer.removeField("text");
			TestClass read = kryo.readObject(new Input(output.toBytes()), TestClass.class);
			assertEquals("something", read.text);
			assertEquals(object.other.value, read.other.value);
			CompatibleFieldSerializerTest.assertFieldSettings(serializer);
		}
	}

	@Test
	void testAddedField () {
		TestClass object1 = new TestClass();
		object1.child = new TestClass();
		object1.other = new AnotherClass();
		object1.other.value = "meow";

		TaggedFieldSerializer serializer = new TaggedFieldSerializer(kryo, TestClass.class);
		serializer.removeField("text");
		kryo.register(TestClass.class, serializer);
		kryo.register(AnotherClass.class, new TaggedFieldSerializer(kryo, AnotherClass.class));
		kryo.register(RecordClass.class, new TaggedFieldSerializer(kryo, AnotherClass.class));
		roundTrip(43, object1);

		kryo.register(TestClass.class, new TaggedFieldSerializer(kryo, TestClass.class));
		Object object2 = kryo.readClassAndObject(input);
		assertEquals(object1, object2);
	}

	/** Serializes an array with a Class with two tagged fields. Then deserializes it using a serializer that has removed some
	 * fields to simulate a past version of the compiled application. An array is used to ensure subsequent bytes in the stream are
	 * unaffected. */
	@Test
	void testForwardCompatibility () {
		FutureClass futureObject = new FutureClass();
		futureObject.value = 3;
		futureObject.futureString = "future";
		futureObject.futureClass2 = new FutureClass2();
		futureObject.futureClass2.text = "futureText";
		futureObject.futureClass2.moo = 13;
		futureObject.futureClass2.moo2 = 9000L;
		futureObject.futureClass2.zzz = 15;
		futureObject.futureClass2.fc2 = new FutureClass2();
		futureObject.futureClass2.fc2.text = "inner futureText";
		futureObject.futureClass2.fc2.moo = 254;
		futureObject.futureClass2.fc2.moo2 = 1L;
		futureObject.futureClass2.fc2.zzz = 503;
		Object[] futureArray = new Object[2];
		futureArray[0] = futureObject;
		futureArray[1] = new TestClass();

		TaggedFieldSerializerFactory factory = new TaggedFieldSerializerFactory();
		factory.getConfig().setChunkedEncoding(true);
		kryo.setDefaultSerializer(factory);
		kryo.register(TestClass.class);
		kryo.register(RecordClass.class);
		kryo.register(Object[].class);
		TaggedFieldSerializer<FutureClass> futureSerializer = new TaggedFieldSerializer(kryo, FutureClass.class);
		futureSerializer.getTaggedFieldSerializerConfig().setChunkedEncoding(true);
		futureSerializer.updateFields();
		kryo.register(FutureClass.class, futureSerializer);
		TaggedFieldSerializer<FutureClass2> futureSerializer2 = new TaggedFieldSerializer(kryo, FutureClass2.class);
		futureSerializer2.getTaggedFieldSerializerConfig().setChunkedEncoding(true);
		futureSerializer2.updateFields();
		kryo.register(FutureClass2.class, futureSerializer2);

		ByteArrayOutputStream outStream = new ByteArrayOutputStream();
		output = new Output(outStream);
		kryo.writeClassAndObject(output, futureArray);
		output.flush();
		byte[] futureArrayData = outStream.toByteArray();

		TaggedFieldSerializer<FutureClass> presentSerializer = new TaggedFieldSerializer(kryo, FutureClass.class);
		presentSerializer.getTaggedFieldSerializerConfig().setChunkedEncoding(true);
		presentSerializer.updateFields();
		presentSerializer.removeField("futureString"); // simulate past version of application
		kryo.register(FutureClass.class, presentSerializer);
		TaggedFieldSerializer<FutureClass2> presentSerializer2 = new TaggedFieldSerializer(kryo, FutureClass2.class);
		presentSerializer2.getTaggedFieldSerializerConfig().setChunkedEncoding(true);
		presentSerializer2.updateFields();
		presentSerializer2.removeField("zzz"); // simulate past version of application
		presentSerializer2.removeField("fc2"); // simulate past version of application
		kryo.register(FutureClass2.class, presentSerializer2);

		ByteArrayInputStream inStream = new ByteArrayInputStream(futureArrayData);
		input = new Input(inStream);
		Object[] presentArray = (Object[])kryo.readClassAndObject(input);
		FutureClass presentObject = (FutureClass)presentArray[0];
		assertNotEquals(futureObject, presentObject);
		assertTrue(presentObject.pastEquals(futureObject));
		assertEquals(futureArray[1], presentArray[1]);
	}

	@Test
	void testTaggedRecordNewToOld() {
		final RecordClass recordClass = new RecordClass("1", 2, 3L, 4d);

		final TaggedFieldSerializer.TaggedFieldSerializerConfig cfg = new TaggedFieldSerializer.TaggedFieldSerializerConfig();
		cfg.setChunkedEncoding(true);
		cfg.setReadUnknownTagData(true);
		kryo.setDefaultSerializer(new TaggedFieldSerializerFactory(cfg));
		kryo.register(RecordClass.class);
		kryo.register(OldRecordClass.class);

		Output output = new Output(2048, -1);
		kryo.writeObject(output, recordClass);
		output.close();

		Input input = new Input(output.toBytes());
		Object deserialized = kryo.readObject(input, OldRecordClass.class);
		input.close();

		assertNotNull(deserialized);
	}

	@Test
	void testTaggedRecordOldToNew() {
		final OldRecordClass recordClass = new OldRecordClass(3L, 4d, 2);

		kryo.setDefaultSerializer(TaggedFieldSerializer.class);
		kryo.register(RecordClass.class);
		kryo.register(OldRecordClass.class);

		Output output = new Output(2048, -1);
		kryo.writeObject(output, recordClass);
		output.close();

		Input input = new Input(output.toBytes());
		Object deserialized = kryo.readObject(input, RecordClass.class);
		input.close();

		assertNotNull(deserialized);
	}

	/** Attempts to register a class with a field tagged with a value already used in its superclass. Should receive
	 * IllegalArgumentException. */
	@Test
	void testInvalidTagValue () {
		Kryo newKryo = new Kryo();
		newKryo.setReferences(true);
		TaggedFieldSerializerFactory factory = new TaggedFieldSerializerFactory();
		factory.getConfig().setChunkedEncoding(true);
		kryo.setDefaultSerializer(factory);
		newKryo.setDefaultSerializer(TaggedFieldSerializer.class);

		boolean receivedIAE = false;
		try {
			newKryo.register(IncompatibleClass.class);
		} catch (IllegalArgumentException ex) {
			receivedIAE = true;
		}
		assertTrue(receivedIAE);
	}

	// https://github.com/EsotericSoftware/kryo/issues/774
	@Test
	void testClassWithObjectField() {
		TaggedFieldSerializer<ClassWithObjectField> serializer = new TaggedFieldSerializer<>(kryo, ClassWithObjectField.class);
		final TaggedFieldSerializer.TaggedFieldSerializerConfig config = serializer.getTaggedFieldSerializerConfig();
		config.setChunkedEncoding(true);
		config.setReadUnknownTagData(true);
		kryo.register(ClassWithObjectField.class, serializer);

		roundTrip(9, new ClassWithObjectField(123));
		roundTrip(10, new ClassWithObjectField("foo"));
	}

	@Test
	void testIncompatibleType () {
		TaggedFieldSerializerFactory factory = new TaggedFieldSerializerFactory();
		factory.getConfig().setReadUnknownTagData(true);
		kryo.setDefaultSerializer(factory);
		kryo.register(ObjectTag.class, 100);
		Output output = new Output(64);
		kryo.writeObject(output, new ObjectTag());
		byte[] bytes = output.toBytes();

		Kryo reader = new Kryo();
		reader.setDefaultSerializer(factory);
		reader.register(NumberTag.class, 100);
		// The type is checked before the value is read, not by setting the field afterwards.
		KryoException ex = assertThrows(KryoException.class, () -> reader.readObject(new Input(bytes), NumberTag.class));
		assertTrue(ex.getMessage().startsWith("Read type is incompatible with the field type: String -> java.lang.Number"),
			ex.getMessage());
	}

	@Test
	void testIncompatibleTypeChunked () {
		TaggedFieldSerializerFactory factory = new TaggedFieldSerializerFactory();
		factory.getConfig().setReadUnknownTagData(true);
		factory.getConfig().setChunkedEncoding(true);
		kryo.setDefaultSerializer(factory);
		kryo.register(ObjectTag.class, 100);
		Output output = new Output(64);
		kryo.writeObject(output, new ObjectTag());

		Kryo reader = new Kryo();
		reader.setDefaultSerializer(factory);
		reader.register(NumberTag.class, 100);
		// Chunked encoding skips the incompatible value and reads the other fields.
		NumberTag read = reader.readObject(new Input(output.toBytes()), NumberTag.class);
		assertNull(read.value);
		assertEquals("z", read.z);
	}

	@Test
	void testProxy () {
		// A proxy is written as InvocationHandler, which is compatible with a field of an interface type.
		TaggedFieldSerializerFactory factory = new TaggedFieldSerializerFactory();
		factory.getConfig().setReadUnknownTagData(true);
		kryo.setDefaultSerializer(factory);
		kryo.register(ProxyTag.class);
		kryo.register(InvocationHandler.class, new JavaSerializer());
		ProxyTag object = new ProxyTag();
		object.value = (Runnable)Proxy.newProxyInstance(getClass().getClassLoader(), new Class[] {Runnable.class},
			new NameHandler());
		Output output = new Output(1024);
		kryo.writeObject(output, object);
		assertEquals("name", kryo.readObject(new Input(output.toBytes()), ProxyTag.class).value.toString());
	}

	// The chunked input the field values are read from has the maxArraySize of the outer input.
	@Test
	void testMaxArraySizeWithChunkedEncoding () {
		TaggedFieldSerializer<ClassWithObjectField> serializer = new TaggedFieldSerializer<>(kryo, ClassWithObjectField.class);
		serializer.getTaggedFieldSerializerConfig().setChunkedEncoding(true);
		kryo.register(ClassWithObjectField.class, serializer);
		kryo.register(byte[].class);

		Output output = new Output(64);
		kryo.writeObject(output, new ClassWithObjectField(new byte[11]));
		Input input = new Input(output.toBytes());
		input.setMaxArraySize(11);
		assertEquals(11, ((byte[])kryo.readObject(input, ClassWithObjectField.class).value).length);
		Input limited = new Input(output.toBytes());
		limited.setMaxArraySize(10);
		KryoException ex = assertThrows(KryoException.class, () -> kryo.readObject(limited, ClassWithObjectField.class));
		assertTrue(ex.getMessage().contains("maxArraySize"), ex.getMessage());
	}

	public static class ClassWithObjectField {
		@Tag(0)
		Object value;

		public ClassWithObjectField() { }

		public ClassWithObjectField(Object value) {
			this.value = value;
		}

		@Override
		public boolean equals(Object o) {
			if (this == o) return true;
			if (o == null || getClass() != o.getClass()) return false;
			ClassWithObjectField wrapper = (ClassWithObjectField) o;
			return Objects.equals(value, wrapper.value);
		}
	}

	public static class TestClass {
		@Tag(0) public String text = "something";
		@Tag(1) public int moo = 120;
		@Tag(2) public long moo2 = 1234120;
		@Tag(3) public TestClass child;
		@Tag(4) public int zzz = 123;
		@Tag(5) public AnotherClass other;
		@Tag(6) public RecordClass record;
		@Tag(7) @Deprecated public int ignored;

		public boolean equals (Object obj) {
			if (this == obj) return true;
			if (obj == null) return false;
			if (getClass() != obj.getClass()) return false;
			TestClass other = (TestClass)obj;
			if (child == null) {
				if (other.child != null) return false;
			} else if (!child.equals(other.child)) return false;
			if (moo != other.moo) return false;
			if (moo2 != other.moo2) return false;
			if (text == null) {
				if (other.text != null) return false;
			} else if (!text.equals(other.text)) return false;
			if (zzz != other.zzz) return false;
			if (!Objects.equals(record, other.record)) return false;
			return true;
		}
	}

	public static class IncompatibleClass extends TestClass {
		@Tag(3) public int poorlyTaggedField = 5;
	}

	public static class AnotherClass {
		@Tag(1) String value;
	}

	public record OldRecordClass(@Tag(0) long x, @Tag(1) double y, @Tag(2) int width) { }

	public record RecordClass(@Tag(3) String height, @Tag(2) int width, @Tag(0) long x, @Tag(1) double y) { }

	private static class FutureClass {
		@Tag(0) public Integer value;
		@Tag(1) public FutureClass2 futureClass2;
		@Tag(value = 2) public String futureString = "unchanged";

		public boolean equals (Object obj) {
			if (this == obj) return true;
			if (obj == null) return false;
			if (getClass() != obj.getClass()) return false;
			FutureClass other = (FutureClass)obj;
			if (futureString == null) {
				if (other.futureString != null) return false;
			} else if (!futureString.equals(other.futureString)) return false;
			if (futureClass2 == null) {
				if (other.futureClass2 != null) return false;
			} else if (!futureClass2.equals(other.futureClass2)) return false;
			if (value == null) {
				if (other.value != null) return false;
			} else if (!value.equals(other.value)) return false;
			return true;
		}

		/** What equals(Object) would have been before the chunked fields were added to the class. */
		public boolean pastEquals (Object obj) {
			if (this == obj) return true;
			if (obj == null) return false;
			if (getClass() != obj.getClass()) return false;
			FutureClass other = (FutureClass)obj;
			if (futureClass2 == null) {
				if (other.futureClass2 != null) return false;
			} else if (!futureClass2.pastEquals(other.futureClass2)) return false;
			if (value == null) {
				if (other.value != null) return false;
			} else if (!value.equals(other.value)) return false;
			return true;
		}
	}

	private static class FutureClass2 {
		@Tag(0) public String text = "something";
		@Tag(1) public int moo = 120;
		@Tag(2) public long moo2 = 1234120;
		@Tag(value = 3) public int zzz = 123;
		@Tag(value = 4) public FutureClass2 fc2;

		public boolean equals (Object obj) {
			if (this == obj) return true;
			if (obj == null) return false;
			if (getClass() != obj.getClass()) return false;
			FutureClass2 other = (FutureClass2)obj;
			if (fc2 == null) {
				if (other.fc2 != null) return false;
			} else if (!fc2.equals(other.fc2)) return false;
			if (moo != other.moo) return false;
			if (moo2 != other.moo2) return false;
			if (text == null) {
				if (other.text != null) return false;
			} else if (!text.equals(other.text)) return false;
			if (zzz != other.zzz) return false;
			return true;
		}

		/** What equals(Object) would have been before the chunked fields were added to the class. */
		public boolean pastEquals (Object obj) {
			if (this == obj) return true;
			if (obj == null) return false;
			if (getClass() != obj.getClass()) return false;
			FutureClass2 other = (FutureClass2)obj;
			if (moo != other.moo) return false;
			if (moo2 != other.moo2) return false;
			if (text == null) {
				if (other.text != null) return false;
			} else if (!text.equals(other.text)) return false;
			return true;
		}
	}

	public static class DuplicateTags {
		@Tag(5) int a;
		@Tag(5) int b;
	}

	public record OldPrimitiveRecord(@Tag(0) long x) { }

	public record NewPrimitiveRecord(@Tag(0) long x, @Tag(1) int added, @Tag(2) boolean flag) { }


	// https://github.com/EsotericSoftware/kryo/issues/851
	@Test
	void testNullOverwritesDefaultValue () {
		TaggedFieldSerializer.TaggedFieldSerializerConfig config = new TaggedFieldSerializer.TaggedFieldSerializerConfig();
		config.setReadUnknownTagData(true);
		kryo.setDefaultSerializer(new TaggedFieldSerializerFactory(config));
		kryo.register(DefaultValue.class);

		// A non-null value is written and read first, so the field has been used with a value class before.
		Output output = new Output(64);
		kryo.writeObject(output, new DefaultValue(5));
		kryo.writeObject(output, new DefaultValue(null));
		Input input = new Input(output.toBytes());
		assertEquals(5, kryo.readObject(input, DefaultValue.class).value);
		assertNull(kryo.readObject(input, DefaultValue.class).value);
	}

	// https://github.com/EsotericSoftware/kryo/issues/1098
	@Test
	void testRemovedGenericField () {
		TaggedFieldSerializer.TaggedFieldSerializerConfig config = new TaggedFieldSerializer.TaggedFieldSerializerConfig();
		config.setReadUnknownTagData(true);
		kryo.setDefaultSerializer(new TaggedFieldSerializerFactory(config));
		kryo.register(ArrayList.class);
		kryo.register(GenericField.class);
		kryo.register(WithoutGenericField.class);

		Output output = new Output(1024);
		kryo.writeObject(output, new GenericField());
		WithoutGenericField read = kryo.readObject(new Input(output.toBytes()), WithoutGenericField.class);
		assertEquals("a", read.a);
		assertEquals("z", read.z);
	}

	@Test
	void testGenericTypeOfOuterField () {
		// The type argument of the field holding the object must not be used for the object's fields.
		TaggedFieldSerializer.TaggedFieldSerializerConfig config = new TaggedFieldSerializer.TaggedFieldSerializerConfig();
		config.setReadUnknownTagData(true);
		kryo.register(ArrayList.class);
		kryo.register(GenericBox.class, new TaggedFieldSerializer<>(kryo, GenericBox.class, config));
		kryo.register(GenericBoxHolder.class, new TaggedFieldSerializer<>(kryo, GenericBoxHolder.class));
		GenericBoxHolder holder = new GenericBoxHolder();
		holder.box = new GenericBox<>();
		holder.box.ids = new ArrayList<>(List.of(1L, 2L));
		holder.box.value = new ArrayList<>(List.of("x"));

		Output output = new Output(1024);
		kryo.writeObject(output, holder);
		GenericBoxHolder read = kryo.readObject(new Input(output.toBytes()), GenericBoxHolder.class);
		assertEquals(holder.box.ids, read.box.ids);
		assertEquals(holder.box.value, read.box.value);
	}

	public static class GenericBox<T> {
		@Tag(0) public List<Long> ids;
		@Tag(1) public T value;
	}

	public static class GenericBoxHolder {
		@Tag(0) public GenericBox<List<String>> box;
	}

	public static class GenericField {
		@Tag(0) public String a = "a";
		@Tag(1) public List<String> list = new ArrayList<>(List.of("x", "y"));
		@Tag(2) public String z = "z";
	}

	public static class WithoutGenericField {
		@Tag(0) public String a;
		@Tag(2) public String z;
	}

	public static class DefaultValue {
		@Tag(0) public Integer value = 10;

		public DefaultValue () {
		}

		public DefaultValue (Integer value) {
			this.value = value;
		}
	}

	public static class ObjectTag {
		@Tag(1) public Object value = "string";
		@Tag(2) public String z = "z";
	}

	public static class NumberTag {
		@Tag(1) public Number value;
		@Tag(2) public String z;
	}

	public static class ProxyTag {
		@Tag(1) public Runnable value;
	}
}
