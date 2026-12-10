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
import com.esotericsoftware.kryo.KryoException;
import com.esotericsoftware.kryo.KryoTestCase;
import com.esotericsoftware.kryo.Serializer;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;
import com.esotericsoftware.kryo.serializers.DefaultSerializers.AtomicIntegerSerializer;
import com.esotericsoftware.kryo.util.MapReferenceResolver;
import com.esotericsoftware.kryo.util.Util;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Calendar;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.SimpleTimeZone;
import java.util.TimeZone;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/** @author Nathan Sweet */
class DefaultSerializersTest extends KryoTestCase {
	{
		supportsCopy = true;
	}

	// A corrupt negative byte count is rejected before it is decremented, where Integer.MIN_VALUE wrapped to Integer.MAX_VALUE
	// and reading the unscaled value asked for a byte[] of Integer.MAX_VALUE.
	@Test
	void testNegativeBigNumberLength () {
		kryo.register(BigInteger.class);
		kryo.register(BigDecimal.class);
		for (int length : new int[] {-1, Integer.MIN_VALUE}) { // Byte count + 1.
			Output output = new Output(16);
			output.writeVarInt(length, true);
			byte[] bytes = output.toBytes();
			for (Class type : new Class[] {BigInteger.class, BigDecimal.class}) {
				for (Input input : new Input[] {new Input(bytes), new Input(new ByteArrayInputStream(bytes))}) {
					KryoException ex = assertThrows(KryoException.class, () -> kryo.readObject(input, type));
					assertTrue(ex.getMessage().startsWith("Declared size is negative: " + (length - 1L)), ex.getMessage());
				}
			}
		}
	}

	@Test
	void testBoolean () {
		roundTrip(2, true);
		roundTrip(2, false);
	}

	@Test
	void testByte () {
		roundTrip(2, (byte)1);
		roundTrip(2, (byte)125);
		roundTrip(2, (byte)-125);
	}

	@Test
	void testChar () {
		roundTrip(3, 'a');
		roundTrip(3, 'z');
	}

	@Test
	void testDouble () {
		roundTrip(9, 0d);
		roundTrip(9, 1234d);
		roundTrip(9, 1234.5678d);
	}

	@Test
	void testFloat () {
		roundTrip(5, 0f);
		roundTrip(5, 123f);
		roundTrip(5, 123.456f);
	}

	@Test
	void testInt () {
		roundTrip(2, 0);
		roundTrip(2, 63);
		roundTrip(3, 64);
		roundTrip(3, 127);
		roundTrip(3, 128);
		roundTrip(3, 8191);
		roundTrip(4, 8192);
		roundTrip(4, 16383);
		roundTrip(4, 16384);
		roundTrip(5, 2097151);
		roundTrip(4, 1048575);
		roundTrip(5, 134217727);
		roundTrip(6, 268435455);
		roundTrip(6, 134217728);
		roundTrip(6, 268435456);
		roundTrip(2, -64);
		roundTrip(3, -65);
		roundTrip(3, -8192);
		roundTrip(4, -1048576);
		roundTrip(5, -134217728);
		roundTrip(6, -134217729);
	}

	@Test
	void testLong () {
		roundTrip(2, 0l);
		roundTrip(2, 63l);
		roundTrip(3, 64l);
		roundTrip(3, 127l);
		roundTrip(3, 128l);
		roundTrip(3, 8191l);
		roundTrip(4, 8192l);
		roundTrip(4, 16383l);
		roundTrip(4, 16384l);
		roundTrip(5, 2097151l);
		roundTrip(4, 1048575l);
		roundTrip(5, 134217727l);
		roundTrip(6, 268435455l);
		roundTrip(6, 134217728l);
		roundTrip(6, 268435456l);
		roundTrip(2, -64l);
		roundTrip(3, -65l);
		roundTrip(3, -8192l);
		roundTrip(4, -1048576l);
		roundTrip(5, -134217728l);
		roundTrip(6, -134217729l);
		roundTrip(10, 2368365495612416452l);
		roundTrip(10, -2368365495612416452l);
	}

	@Test
	void testShort () {
		roundTrip(3, (short)0);
		roundTrip(3, (short)123);
		roundTrip(3, (short)123);
		roundTrip(3, (short)-123);
		roundTrip(3, (short)250);
		roundTrip(3, (short)123);
		roundTrip(3, (short)400);
	}

	@Test
	void testString () {
		kryo = new Kryo();
		kryo.setReferences(true);
		// Strings don't use references by default.
		roundTrip(5, "meow");
		roundTrip(69, "abcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdef");
		kryo.setReferenceResolver(new MapReferenceResolver() {
			public boolean useReferences (Class type) {
				return !Util.isWrapperClass(type) && !Util.isEnum(type);
			}
		});
		roundTrip(6, "meow");
		roundTrip(70, "abcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdef");

		kryo.setReferences(false);
		roundTrip(5, "meow");

		roundTrip(3, "a");
		roundTrip(3, "\n");
		roundTrip(2, "");
		roundTrip(100, "ABCDEFGHIJKLMNOPQRSTUVWXYZ\rabcdefghijklmnopqrstuvwxyz\n1234567890\t\"!`?'.,;:()[]{}<>|/@\\^$-%+=#_&~*");

		roundTrip(21, "abcdef\u00E1\u00E9\u00ED\u00F3\u00FA\u7C9F");
	}

	@Test
	void testVoid () {
		roundTrip(1, (Void)null);
	}

	@Test
	void testNull () {
		kryo = new Kryo();
		kryo.register(ArrayList.class);
		kryo.setReferences(true);
		roundTrip(1, null);
		testNull(Long.class);
		testNull(ArrayList.class);

		kryo.setReferences(false);
		roundTrip(1, null);
		testNull(Long.class);
		testNull(ArrayList.class);
	}

	private void testNull (Class type) {
		kryo.writeObjectOrNull(output, null, type);
		input = new Input(output.toBytes());
		Object object = kryo.readObjectOrNull(input, type);
		assertNull(object);
	}

	@Test
	void testDateSerializer () {
		kryo.register(Date.class);
		roundTrip(10, new Date(-1234567));
		roundTrip(2, new Date(0));
		roundTrip(4, new Date(1234567));
		roundTrip(10, new Date(-1234567));

		kryo.register(java.sql.Date.class);
		assertEquals(DefaultSerializers.SqlDateSerializer.class, kryo.getSerializer(java.sql.Date.class).getClass());
		roundTrip(10, new java.sql.Date(Long.MIN_VALUE));
		roundTrip(2, new java.sql.Date(0));
		roundTrip(4, new java.sql.Date(1234567));
		roundTrip(10, new java.sql.Date(Long.MAX_VALUE));
		roundTrip(10, new java.sql.Date(-1234567));

		kryo.register(java.sql.Time.class);
		assertEquals(DefaultSerializers.SqlTimeSerializer.class, kryo.getSerializer(java.sql.Time.class).getClass());
		roundTrip(10, new java.sql.Time(Long.MIN_VALUE));
		roundTrip(2, new java.sql.Time(0));
		roundTrip(4, new java.sql.Time(1234567));
		roundTrip(10, new java.sql.Time(Long.MAX_VALUE));
		roundTrip(10, new java.sql.Time(-1234567));

		kryo.register(java.sql.Timestamp.class, new DefaultSerializers.DateSerializer());
		roundTrip(10, new java.sql.Timestamp(Long.MIN_VALUE));
		roundTrip(2, new java.sql.Timestamp(0));
		roundTrip(4, new java.sql.Timestamp(1234567));
		roundTrip(10, new java.sql.Timestamp(Long.MAX_VALUE));
		roundTrip(10, new java.sql.Timestamp(-1234567));
	}

	@Test
	void testTimestampSerializer () {
		kryo.register(java.sql.Timestamp.class);
		roundTrip(11, newTimestamp(Long.MIN_VALUE+808, 0)); // Smallest valid size
		roundTrip(15, newTimestamp(Long.MIN_VALUE+808, 999_999_999));
		roundTrip(11, newTimestamp(Long.MAX_VALUE, 0));
		roundTrip(14, newTimestamp(Long.MAX_VALUE, 268_435_455)); // Largest valid size
		roundTrip(3, newTimestamp(0, 0));
		roundTrip(7, newTimestamp(0, 999_999_999));
		roundTrip(8, newTimestamp(1234567, 123_456_789));
		roundTrip(11, newTimestamp(-1234567, 0));
		roundTrip(11, newTimestamp(-1234567, 1));
		roundTrip(14, newTimestamp(-1234567, 123_456_789));
	}

	private java.sql.Timestamp newTimestamp(long time, int nanos) {
		java.sql.Timestamp t = new java.sql.Timestamp(time);
		t.setNanos(nanos);
		return t;
	}

	@Test
	void testBigDecimalSerializer () {
		kryo.register(BigDecimal.class);
		kryo.register(BigDecimalSubclass.class);
		roundTrip(4, BigDecimal.ZERO);

		// postive values
		roundTrip(5, BigDecimal.valueOf(12345, 2));
		roundTrip(7, new BigDecimal("12345.12345"));
		roundTrip(4, BigDecimal.ONE);
		roundTrip(4, BigDecimal.TEN);
		roundTrip(5, new BigDecimalSubclass(new BigInteger("12345"), 2));
		roundTrip(7, new BigDecimalSubclass("12345.12345"));
		roundTrip(11, BigDecimal.valueOf(Long.MAX_VALUE, 2));
		roundTrip(12, BigDecimal.valueOf(Long.MAX_VALUE, 2).add(BigDecimal.valueOf(1, 2)));

		// negative values
		roundTrip(5, BigDecimal.valueOf(-12345, 2));
		roundTrip(7, new BigDecimal("-12345.12345"));
		roundTrip(4, BigDecimal.ONE.negate());
		roundTrip(4, BigDecimal.TEN.negate());
		roundTrip(5, new BigDecimalSubclass(new BigInteger("-12345"), 2));
		roundTrip(7, new BigDecimalSubclass("-12345.12345"));
		roundTrip(11, BigDecimal.valueOf(Long.MIN_VALUE, 2));
		roundTrip(12, BigDecimal.valueOf(Long.MIN_VALUE, 2).subtract(BigDecimal.valueOf(1, 2)));
	}

	@Test
	void testBigDecimalSerializerBackwardCompatibility () {
		kryo.register(BigDecimal.class);
		output = new Output(8, -1);
		input = new Input();
		for (int i = -100000; i < 100000; i++) {
			output.reset(); input.reset();
			BigDecimal decimal = BigDecimal.valueOf(i, 2);

			// that's how it was serialized before optimization for small values was implemented
			byte[] expectedBytes = decimal.unscaledValue().toByteArray();
			int expectedLength = expectedBytes.length;

			// make sure that after optimizations it is serialized in the same way
			kryo.writeObject(output, decimal);
			input.setBuffer(output.getBuffer());
			int actualLength = input.readVarInt(true) - 1;
			byte[] actualBytes = input.readBytes(actualLength);

			assertArrayEquals(expectedBytes, actualBytes, () -> String.format(
					"for %s expected %s but got %s",
					decimal, Arrays.toString(expectedBytes), Arrays.toString(actualBytes)
			));
			assertEquals(expectedLength, actualLength);
			assertEquals(decimal.scale(), input.readInt(false));

			// additionaly make sure that after deserialization we get the same value
			input.reset();
			BigDecimal actual = kryo.readObject(input, BigDecimal.class);
			assertEquals(decimal, actual);
		}
	}

	@Test
	void testBigIntegerSerializer () {
		kryo.register(BigInteger.class);
		kryo.register(BigIntegerSubclass.class);
		roundTrip(8, BigInteger.valueOf(1270507903945L));
		roundTrip(3, BigInteger.ZERO);
		roundTrip(3, BigInteger.ONE);
		roundTrip(3, BigInteger.TEN);
		roundTrip(8, new BigIntegerSubclass("1270507903945"));
	}

	@Test
	void testEnumSerializer () {
		kryo.register(TestEnum.class);
		roundTrip(2, TestEnum.a);
		roundTrip(2, TestEnum.b);
		roundTrip(2, TestEnum.c);

		kryo = new Kryo();
		kryo.setRegistrationRequired(false);
		roundTrip(72, TestEnum.c);
	}

	@Test
	void testEnumSetSerializer () {
		kryo.register(EnumSet.class);
		kryo.register(TestEnum.class);
		roundTrip(5, EnumSet.of(TestEnum.a, TestEnum.c));
		roundTrip(4, EnumSet.of(TestEnum.a));
		roundTrip(6, EnumSet.allOf(TestEnum.class));

		// Test empty EnumSet
		roundTrip(3, EnumSet.noneOf(TestEnum.class));

		kryo = new Kryo();
		kryo.setRegistrationRequired(false);
		kryo.setReferences(true);
		roundTrip(94, EnumSet.of(TestEnum.a, TestEnum.c)); // The name of EnumSet, not of the implementation class.
		assertEquals(EnumSet.class, kryo.getRegistration(EnumSet.of(TestEnum.a).getClass()).getType());
	}

	// An enum set of an enum without constants is empty, so the element type is taken from the serialized form of the set.
	@Test
	void testEnumSetOfEnumWithoutConstants () {
		kryo.register(EnumSet.class);
		kryo.register(EmptyEnum.class);
		EnumSet<EmptyEnum> set = roundTrip(3, EnumSet.noneOf(EmptyEnum.class));
		assertEquals(EmptyEnum.class, EnumMapSerializer.enumType(set));
	}

	// Invalid enum data throws a KryoException that names the enum, not a NullPointerException.
	@Test
	void testInvalidEnumData () {
		kryo.register(EnumSet.class);
		kryo.register(EnumMap.class);
		kryo.register(TestEnum.class);
		kryo.register(String.class);

		Output output = new Output(64);
		kryo.writeObject(output, EnumSet.of(TestEnum.a));
		byte[] bytes = output.toBytes();
		bytes[bytes.length - 1] = 9; // Ordinal 8.
		assertInvalid("Invalid ordinal for enum \"" + TestEnum.class.getName() + "\": 8", bytes, EnumSet.class);
		bytes[bytes.length - 1] = 0; // Null.
		assertInvalid("Invalid EnumSet element for enum \"" + TestEnum.class.getName() + "\": null", bytes, EnumSet.class);

		output = new Output(64);
		kryo.writeClass(output, String.class);
		output.writeVarInt(0, true);
		assertInvalid("Invalid EnumSet element type: java.lang.String", output.toBytes(), EnumSet.class);
		output = new Output(64);
		kryo.writeClass(output, null);
		output.writeVarInt(0, true);
		assertInvalid("Invalid EnumSet element type: null", output.toBytes(), EnumSet.class);

		output = new Output(64);
		EnumMap<TestEnum, Object> map = new EnumMap<>(TestEnum.class);
		map.put(TestEnum.a, null);
		kryo.writeObject(output, map);
		bytes = output.toBytes();
		bytes[bytes.length - 2] = 9; // Ordinal 8 of the key, followed by the null value.
		assertInvalid("Invalid ordinal for enum \"" + TestEnum.class.getName() + "\": 8", bytes, EnumMap.class);
	}

	// The number of elements of an EnumSet is checked against maxArraySize before they are read.
	@Test
	void testEnumSetMaxArraySize () {
		kryo.register(EnumSet.class);
		kryo.register(TestEnum.class);
		Output output = new Output(64);
		kryo.writeObject(output, EnumSet.allOf(TestEnum.class));
		Input input = new Input(output.toBytes());
		input.setMaxArraySize(1);
		KryoException ex = assertThrows(KryoException.class, () -> kryo.readObject(input, EnumSet.class));
		assertTrue(ex.getMessage().contains("maxArraySize"), ex.getMessage());
	}

	private void assertInvalid (String message, byte[] bytes, Class type) {
		KryoException ex = assertThrows(KryoException.class, () -> kryo.readObject(new Input(bytes), type));
		assertTrue(ex.getMessage().startsWith(message), ex.getMessage());
	}

	@Test
	void testClassOfImplementationClasses () {
		// The classes Kryo serializes as another class are read as that class, see ClassSerializer.
		// Big5 is loaded by the platform class loader on some JDKs (jdk.charsets module), by the bootstrap class loader on others.
		Class big5 = Charset.forName("Big5").getClass();
		ClassLoader big5Loader = big5.getClassLoader();
		assertTrue(big5Loader == null || big5Loader == ClassLoader.getPlatformClassLoader(), String.valueOf(big5Loader));
		Class[] classes = {TestEnumWithMethods.a.getClass(), EnumSet.of(TestEnum.a).getClass(), Charset.forName("UTF-8").getClass(),
			big5, TimeZone.getTimeZone("Europe/Berlin").getClass()};
		Class[] expected = {TestEnumWithMethods.class, EnumSet.class, Charset.class, Charset.class, TimeZone.class};
		for (boolean registered : new boolean[] {false, true}) {
			kryo = new Kryo();
			kryo.setRegistrationRequired(registered);
			kryo.register(Class.class);
			if (registered) for (Class type : expected)
				kryo.register(type);
			for (int i = 0; i < classes.length; i++) {
				Output output = new Output(128);
				kryo.writeObject(output, classes[i]);
				assertEquals(expected[i], kryo.readObject(new Input(output.toBytes()), Class.class));
			}
		}
	}

	@Test
	void testEnumSerializerWithMethods () {
		kryo.register(TestEnumWithMethods.class);
		roundTrip(2, TestEnumWithMethods.a);
		roundTrip(2, TestEnumWithMethods.b);
		roundTrip(2, TestEnumWithMethods.c);

		kryo = new Kryo();
		kryo.setRegistrationRequired(false);
		roundTrip(83, TestEnumWithMethods.c); // The name of the enum, not of the body of the constant.
	}

	@Test
	void testCollectionsMethods () {
		kryo.setRegistrationRequired(false);
		ArrayList test = new ArrayList();
		test.add(Collections.EMPTY_LIST);
		test.add(Collections.EMPTY_MAP);
		test.add(Collections.EMPTY_SET);
		test.add(Collections.singletonList("meow"));
		test.add(Collections.singletonMap("moo", 1234));
		test.add(Collections.singleton(12.34));
		roundTrip(249, test);
	}

	@Test
	void testArraysAsListUnregistered () {
		kryo.setRegistrationRequired(false);
		roundTrip(29, Arrays.asList());
		roundTrip(37, Arrays.asList(new String[] {"A", "B", "C"}));
	}

	@Test
	void testArraysAsList () {
		kryo.register(Arrays.asList().getClass());
		roundTrip(2, Arrays.asList());
		roundTrip(10, Arrays.asList(new String[] {"A", "B", "C"}));
	}

	@Test
	void testDeepCollectionCloning () {
		kryo.setRegistrationRequired(false);
		Object contents = new Object();
		assertNotEquals(kryo.copy(Collections.singleton(contents)).iterator().next(), contents);
		assertNotEquals(kryo.copy(Collections.singletonList(contents)).iterator().next(), contents);
		assertNotEquals(kryo.copy(Collections.singletonMap(contents, contents)).values().iterator().next(), contents);
	}

	@Test
	void testPriorityQueueCopy () {
		List<Integer> values = Arrays.asList(7, 0, 5, 123, 432);
		PriorityQueue<Integer> queue = new PriorityQueue(3, new Comparator<Integer>() {
			public int compare (Integer o1, Integer o2) {
				return o2 - o1;
			}
		});
		queue.addAll(values);

		kryo.register(PriorityQueue.class);
		PriorityQueue<Integer> copy = kryo.copy(queue);
		assertEquals(queue.peek(), copy.peek());
	}

	@Test
	void testPriorityQueue () {
		List<Integer> values = Arrays.asList(7, 0, 5, 123, 432);
		PriorityQueue<Integer> queue = new PriorityQueue(3, new IntegerComparator());
		queue.addAll(values);

		kryo.register(PriorityQueue.class);
		kryo.register(IntegerComparator.class);
		roundTrip(12, queue);
	}

	@Test
	void testPriorityQueueSubclass () {
		List<Integer> values = Arrays.asList(7, 0, 5, 123, 432);
		PriorityQueue<Integer> queue = new PriorityQueueSubclass(3, new IntegerComparator());
		queue.addAll(values);

		kryo.register(PriorityQueueSubclass.class);
		kryo.register(IntegerComparator.class);
		roundTrip(12, queue);
	}

	@Test
	void testEmptyPriorityQueue () {
		PriorityQueue<Integer> queue = new PriorityQueue();
		kryo.register(PriorityQueue.class);
		roundTrip(3, queue);
	}

	@Test
	void testEmptyPriorityQueueSubclass () {
		PriorityQueue<Integer> queue = new PriorityQueueSubclass();
		kryo.register(PriorityQueueSubclass.class);
		roundTrip(3, queue);
	}

	@Test
	void testConcurrentSkipListSet () {
		kryo.register(ConcurrentSkipListSet.class);
		kryo.register(ConcurrentSkipListSetSubclass.class);
		kryo.register(IntegerComparator.class);
		for (ConcurrentSkipListSet<Integer> set : List.of(new ConcurrentSkipListSet<Integer>(new IntegerComparator()),
			new ConcurrentSkipListSetSubclass(new IntegerComparator()))) {
			set.addAll(Arrays.asList(7, 0, 5, 123));
			for (ConcurrentSkipListSet<Integer> result : List.of(writeRead(set), kryo.copy(set))) {
				assertSame(set.getClass(), result.getClass());
				assertInstanceOf(IntegerComparator.class, result.comparator());
				assertEquals(List.of(123, 7, 5, 0), new ArrayList<>(result));
			}
		}
		assertNull(writeRead(new ConcurrentSkipListSet<Integer>()).comparator());
	}

	@Test
	void testPriorityBlockingQueue () {
		kryo.register(PriorityBlockingQueue.class);
		kryo.register(IntegerComparator.class);
		PriorityBlockingQueue<Integer> queue = new PriorityBlockingQueue<>(3, new IntegerComparator());
		queue.addAll(Arrays.asList(7, 0, 5, 123));
		for (PriorityBlockingQueue<Integer> result : List.of(writeRead(queue), kryo.copy(queue))) {
			assertInstanceOf(IntegerComparator.class, result.comparator());
			assertEquals(123, result.poll());
			assertEquals(7, result.poll());
		}
		assertTrue(writeRead(new PriorityBlockingQueue<Integer>()).isEmpty());
	}

	@Test
	void testReverseOrderComparators () {
		kryo.register(TreeSet.class);
		kryo.register(PriorityQueue.class);
		kryo.register(ConcurrentSkipListMap.class);
		kryo.register(IntegerComparator.class);
		kryo.register(Collections.reverseOrder().getClass());
		kryo.register(Collections.reverseOrder(String.CASE_INSENSITIVE_ORDER).getClass());
		kryo.register(String.CASE_INSENSITIVE_ORDER.getClass());

		TreeSet<String> set = new TreeSet<>(Comparator.reverseOrder());
		set.addAll(Arrays.asList("a", "c", "b"));
		TreeSet<String> readSet = writeRead(set);
		assertSame(Collections.reverseOrder(), readSet.comparator());
		assertEquals(List.of("c", "b", "a"), new ArrayList<>(readSet));

		ConcurrentSkipListMap<String, Integer> map = new ConcurrentSkipListMap<>(Collections.reverseOrder());
		map.put("a", 1);
		map.put("b", 2);
		assertEquals("b", writeRead(map).firstKey());

		PriorityQueue<String> queue = new PriorityQueue<>(Collections.reverseOrder(String.CASE_INSENSITIVE_ORDER));
		queue.addAll(Arrays.asList("a", "C", "b"));
		assertEquals("C", writeRead(queue).poll());

		TreeSet<Integer> custom = new TreeSet<>(Collections.reverseOrder(new IntegerComparator()));
		custom.addAll(Arrays.asList(1, 3, 2));
		assertEquals(List.of(1, 2, 3), new ArrayList<>(writeRead(custom))); // IntegerComparator is reversed already.

		assertSame(String.CASE_INSENSITIVE_ORDER, writeRead(String.CASE_INSENSITIVE_ORDER));
		Comparator reverse = Collections.reverseOrder(new IntegerComparator());
		assertSame(reverse, kryo.copy(reverse));

		// Without fields, the data is the same as with FieldSerializer in Kryo 5.
		Output output = new Output(16);
		kryo.writeObject(output, Collections.reverseOrder());
		kryo.writeObject(output, String.CASE_INSENSITIVE_ORDER);
		assertEquals(0, output.position());
	}

	@Test
	void testBlockingQueues () {
		kryo.register(ArrayBlockingQueue.class);
		kryo.register(LinkedBlockingQueue.class);
		kryo.register(LinkedBlockingDeque.class);
		kryo.register(ArrayBlockingQueueSubclass.class);
		for (BlockingQueue<Integer> queue : List.of(new ArrayBlockingQueue<Integer>(5), new LinkedBlockingQueue<Integer>(7),
			new LinkedBlockingQueue<Integer>(), new LinkedBlockingDeque<Integer>(6), new LinkedBlockingDeque<Integer>(),
			new ArrayBlockingQueueSubclass(4))) {
			for (BlockingQueue<Integer> empty : List.of(writeRead(queue), kryo.copy(queue))) {
				assertSame(queue.getClass(), empty.getClass());
				assertEquals(queue.remainingCapacity(), empty.remainingCapacity());
			}
			queue.addAll(List.of(3, 1, 2));
			for (BlockingQueue<Integer> result : List.of(writeRead(queue), kryo.copy(queue))) {
				assertSame(queue.getClass(), result.getClass());
				assertEquals(queue.remainingCapacity(), result.remainingCapacity()); // The capacity is kept.
				assertEquals(new ArrayList<>(queue), new ArrayList<>(result));
			}
		}
	}

	@Test
	void testBlockingQueueCapacity () {
		// A capacity that can't hold the elements, eg in corrupt data.
		Kryo writer = new Kryo();
		writer.register(ArrayBlockingQueue.class, new DefaultSerializers.ArrayBlockingQueueSerializer() {
			protected void writeHeader (Kryo kryo, Output output, ArrayBlockingQueue queue) {
				output.writeVarInt(2, true);
			}
		});
		ArrayBlockingQueue<Integer> queue = new ArrayBlockingQueue<>(5);
		queue.addAll(List.of(3, 1, 2));
		Output output = new Output(64);
		writer.writeObject(output, queue);
		kryo.register(ArrayBlockingQueue.class);
		KryoException ex = assertThrows(KryoException.class,
			() -> kryo.readObject(new Input(output.toBytes()), ArrayBlockingQueue.class));
		assertTrue(ex.getMessage().startsWith("Invalid capacity: 2"), ex.getMessage());

		// maxArraySize limits the array that ArrayBlockingQueue allocates, but not the capacity of LinkedBlockingQueue.
		output.reset();
		kryo.writeObject(output, queue);
		Input input = new Input(output.toBytes());
		input.setMaxArraySize(4);
		ex = assertThrows(KryoException.class, () -> kryo.readObject(input, ArrayBlockingQueue.class));
		assertTrue(ex.getMessage().startsWith("Capacity larger than maxArraySize: 5 > 4"), ex.getMessage());
		kryo.register(LinkedBlockingQueue.class);
		output.reset();
		kryo.writeObject(output, new LinkedBlockingQueue<>(List.of(1)));
		Input unbounded = new Input(output.toBytes());
		unbounded.setMaxArraySize(4);
		assertEquals(Integer.MAX_VALUE - 1, kryo.readObject(unbounded, LinkedBlockingQueue.class).remainingCapacity());
	}

	@Test
	void testByteBuffer () {
		ByteBuffer heap = ByteBuffer.wrap(new byte[] {1, 2, 3, 4, 5}).limit(4).position(1);
		ByteBuffer direct = ByteBuffer.allocateDirect(6).put(new byte[] {6, 7, 8}).order(ByteOrder.LITTLE_ENDIAN);
		ByteBuffer slice = ByteBuffer.wrap(new byte[] {1, 2, 3, 4}).position(2).slice();
		for (ByteBuffer buffer : List.of(heap, direct, heap.asReadOnlyBuffer(), direct.asReadOnlyBuffer().order(ByteOrder.LITTLE_ENDIAN),
			slice, ByteBuffer.allocate(0))) {
			kryo.register(buffer.getClass());
			for (ByteBuffer result : List.of(writeReadClass(buffer), kryo.copy(buffer))) {
				assertSame(buffer.getClass(), result.getClass());
				assertEquals(buffer.position(), result.position());
				assertEquals(buffer.limit(), result.limit());
				assertEquals(buffer.capacity(), result.capacity());
				assertEquals(buffer.order(), result.order());
				assertEquals(buffer, result); // The bytes from position to limit.
				assertEquals(buffer.duplicate().position(0), result.duplicate().position(0)); // Also the bytes before the position.
			}
		}

		// The position, limit and capacity are checked when reading, eg in corrupt data.
		Output output = new Output(64);
		output.writeByte(0);
		output.writeVarInt(2, true); // Capacity.
		output.writeVarInt(3, true); // Limit.
		output.writeVarInt(0, true); // Position.
		KryoException ex = assertThrows(KryoException.class,
			() -> kryo.readObject(new Input(output.toBytes()), ByteBuffer.allocate(0).getClass()));
		assertEquals("Invalid ByteBuffer, position: 0, limit: 3, capacity: 2", ex.getMessage());

		// A negative value from a corrupt varint.
		output.reset();
		output.writeByte(0);
		output.writeVarInt(2, true);
		output.writeVarInt(1, true);
		output.writeVarInt(-1, true);
		ex = assertThrows(KryoException.class, () -> kryo.readObject(new Input(output.toBytes()), ByteBuffer.allocate(0).getClass()));
		assertEquals("Invalid ByteBuffer, position: -1, limit: 1, capacity: 2", ex.getMessage());
	}

	@Test
	void testEnumMap () {
		kryo.register(EnumMap.class);
		for (Class<? extends Enum> type : List.of(TestEnum.class, BodyEnum.class, EmptyEnum.class)) {
			kryo.register(type);
			EnumMap map = new EnumMap(type);
			for (int i = 0; i < 2; i++) {
				for (EnumMap result : List.of(writeReadClass(map), kryo.copy(map))) {
					assertEquals(map, result);
					assertSame(EnumMap.class, result.getClass());
					// The key type is kept, also for an empty map.
					Enum[] constants = type.getEnumConstants();
					if (constants.length > 0) {
						result.put(constants[0], "x");
						assertThrows(ClassCastException.class, () -> result.put(Thread.State.NEW, "x"));
					}
				}
				for (Enum constant : type.getEnumConstants())
					map.put(constant, constant.name());
			}
		}
	}

	// A null key or a key of another enum, which EnumMap rejects, throws a KryoException with the cause.
	@Test
	void testInvalidEnumMapKey () {
		kryo.register(EnumMap.class);
		kryo.register(TestEnum.class);
		EnumMap<TestEnum, Object> map = new EnumMap<>(TestEnum.class);
		map.put(TestEnum.a, null);
		Output output = new Output(64);
		kryo.writeObject(output, map);
		byte[] bytes = output.toBytes();
		bytes[bytes.length - 2] = 0; // The key, followed by the null value.
		KryoException ex = assertThrows(KryoException.class, () -> kryo.readObject(new Input(bytes), EnumMap.class));
		assertTrue(ex.getMessage().startsWith("Unable to read EnumMap"), ex.getMessage());
		assertInstanceOf(NullPointerException.class, ex.getCause());

		// A key of another enum: the data of a map of TestEnumWithMethods keys with the key type patched to TestEnum.
		kryo.register(TestEnumWithMethods.class);
		EnumMap<TestEnumWithMethods, Object> other = new EnumMap<>(TestEnumWithMethods.class);
		other.put(TestEnumWithMethods.a, null);
		output = new Output(64);
		kryo.writeObject(output, other);
		byte[] otherBytes = output.toBytes();
		bytes[bytes.length - 2] = 1; // Restore the key.
		assertEquals(bytes.length, otherBytes.length);
		int keyType = 0;
		while (bytes[keyType] == otherBytes[keyType])
			keyType++;
		otherBytes[keyType] = bytes[keyType];
		ex = assertThrows(KryoException.class, () -> kryo.readObject(new Input(otherBytes), EnumMap.class));
		assertTrue(ex.getMessage().startsWith("Unable to read EnumMap"), ex.getMessage());
		assertInstanceOf(ClassCastException.class, ex.getCause());
	}

	@Test
	void testEnumMapKeyType () {
		kryo.register(EnumMap.class);
		kryo.register(TestEnum.class);
		kryo.register(String.class);
		// A key type that isn't an enum, eg in corrupt data.
		Output output = new Output(64);
		output.writeByte(1); // Empty map.
		kryo.writeClass(output, String.class);
		KryoException ex = assertThrows(KryoException.class, () -> kryo.readObject(new Input(output.toBytes()), EnumMap.class));
		assertEquals("Invalid EnumMap key type: java.lang.String", ex.getMessage());

		// A registered EnumMapSerializer for an enum type doesn't write the key type, like in Kryo 5.
		Kryo kryo5 = new Kryo();
		kryo5.register(EnumMap.class, new EnumMapSerializer(TestEnum.class));
		kryo5.register(TestEnum.class);
		EnumMap<TestEnum, String> map = new EnumMap<>(TestEnum.class);
		map.put(TestEnum.b, "b");
		Output withType = new Output(64), withoutType = new Output(64);
		kryo.writeObject(withType, map);
		kryo5.writeObject(withoutType, map);
		assertTrue(withoutType.position() < withType.position());
		assertEquals(map, kryo5.readObject(new Input(withoutType.toBytes()), EnumMap.class));
	}

	private <T> T writeReadClass (T object) {
		Output output = new Output(256);
		kryo.writeClassAndObject(output, object);
		return (T)kryo.readClassAndObject(new Input(output.toBytes()));
	}

	enum BodyEnum {
		A {
		},
		B {
		}
	}

	enum EmptyEnum {
	}

	static class ArrayBlockingQueueSubclass extends ArrayBlockingQueue<Integer> {
		public ArrayBlockingQueueSubclass (int capacity) {
			super(capacity);
		}
	}

	// A subclass without a constructor for the comparator or capacity is created with kryo.newInstance, eg with its no-arg
	// constructor, like a subclass of any other collection.
	@Test
	void testSubclassWithoutConstructorArguments () {
		kryo.register(Collections.reverseOrder().getClass());
		for (Class type : new Class[] {FixedTreeSet.class, FixedSkipListSet.class, FixedPriorityQueue.class,
			FixedPriorityBlockingQueue.class, FixedArrayBlockingQueue.class, FixedBlockingQueue.class, FixedBlockingDeque.class,
			FixedTreeMap.class, FixedSkipListMap.class})
			kryo.register(type);

		// The comparator of the no-arg constructor is kept.
		for (Collection<Integer> sorted : List.of(new FixedTreeSet(), new FixedSkipListSet())) {
			sorted.addAll(List.of(1, 2, 3));
			assertEquals(List.of(3, 2, 1), new ArrayList<>(writeRead(sorted)));
			assertEquals(List.of(3, 2, 1), new ArrayList<>(kryo.copy(sorted)));
		}
		for (Map<Integer, Integer> sorted : List.of(new FixedTreeMap(), new FixedSkipListMap())) {
			sorted.putAll(Map.of(1, 1, 2, 2, 3, 3));
			assertEquals(List.of(3, 2, 1), new ArrayList<>(writeRead(sorted).keySet()));
			assertEquals(List.of(3, 2, 1), new ArrayList<>(kryo.copy(sorted).keySet()));
		}
		for (Queue<Integer> queue : List.of(new FixedPriorityQueue(), new FixedPriorityBlockingQueue())) {
			queue.addAll(List.of(1, 2, 3));
			assertEquals(3, writeRead(queue).peek());
			assertEquals(3, kryo.copy(queue).peek());
		}

		// The capacity of the no-arg constructor is kept.
		for (BlockingQueue<Integer> queue : List.of(new FixedArrayBlockingQueue(), new FixedBlockingQueue(),
			new FixedBlockingDeque())) {
			queue.addAll(List.of(1, 2, 3));
			BlockingQueue<Integer> read = writeRead(queue);
			assertEquals(List.of(1, 2, 3), new ArrayList<>(read));
			assertEquals(4, read.remainingCapacity());
			assertEquals(4, kryo.copy(queue).remainingCapacity());
		}
	}

	static class FixedTreeSet extends TreeSet<Integer> {
		public FixedTreeSet () {
			super(Collections.reverseOrder());
		}
	}

	static class FixedSkipListSet extends ConcurrentSkipListSet<Integer> {
		public FixedSkipListSet () {
			super(Collections.reverseOrder());
		}
	}

	static class FixedTreeMap extends TreeMap<Integer, Integer> {
		public FixedTreeMap () {
			super(Collections.reverseOrder());
		}
	}

	static class FixedSkipListMap extends ConcurrentSkipListMap<Integer, Integer> {
		public FixedSkipListMap () {
			super(Collections.reverseOrder());
		}
	}

	static class FixedPriorityQueue extends PriorityQueue<Integer> {
		public FixedPriorityQueue () {
			super(Collections.reverseOrder());
		}
	}

	static class FixedPriorityBlockingQueue extends PriorityBlockingQueue<Integer> {
		public FixedPriorityBlockingQueue () {
			super(11, Collections.reverseOrder());
		}
	}

	static class FixedArrayBlockingQueue extends ArrayBlockingQueue<Integer> {
		public FixedArrayBlockingQueue () {
			super(7);
		}
	}

	static class FixedBlockingQueue extends LinkedBlockingQueue<Integer> {
		public FixedBlockingQueue () {
			super(7);
		}
	}

	static class FixedBlockingDeque extends LinkedBlockingDeque<Integer> {
		public FixedBlockingDeque () {
			super(7);
		}
	}

	private <T> T writeRead (T object) {
		Output output = new Output(1024);
		kryo.writeObject(output, object);
		return (T)kryo.readObject(new Input(output.toBytes()), object.getClass());
	}

	static class ConcurrentSkipListSetSubclass extends ConcurrentSkipListSet<Integer> {
		public ConcurrentSkipListSetSubclass (Comparator comparator) {
			super(comparator);
		}
	}

	@Test
	void testFile () {
		kryo.register(File.class);
		for (File file : new File[] {new File("a/b.txt"), new File("/tmp/c.txt"), new File("")}) {
			assertEquals(file, writeRead(file));
			assertSame(file, kryo.copy(file));
		}
		// A subclass may have more state, so it doesn't use FileSerializer. FieldSerializer may not access the fields of File.
		assertInstanceOf(DefaultSerializers.FileSerializer.class, kryo.getDefaultSerializer(File.class));
		try {
			assertFalse(kryo.getDefaultSerializer(FileSubclass.class) instanceof DefaultSerializers.FileSerializer);
		} catch (RuntimeException ignored) {
		}
	}

	@Test
	void testInetAddress () throws Exception {
		kryo.register(Inet4Address.class);
		kryo.register(Inet6Address.class);
		byte[] loopback6 = InetAddress.getByName("::1").getAddress();
		byte[] mapped = new byte[16];
		mapped[10] = mapped[11] = (byte)0xff;
		mapped[15] = 1;
		for (InetAddress address : new InetAddress[] {InetAddress.getByAddress("host", new byte[] {10, 0, 0, 1}),
			InetAddress.getByAddress(new byte[] {10, 0, 0, 2}), InetAddress.getLoopbackAddress(),
			Inet6Address.getByAddress(null, loopback6, -1), Inet6Address.getByAddress("host6", loopback6, 3),
			Inet6Address.getByAddress(null, loopback6, 0), Inet6Address.getByAddress(null, mapped, -1)}) {
			InetAddress read = writeRead(address);
			assertSame(address.getClass(), read.getClass());
			assertEquals(address, read);
			assertEquals(address.toString(), read.toString()); // Host name and scope.
		}
	}

	@Test
	void testInetSocketAddress () throws Exception {
		kryo.register(InetSocketAddress.class);
		for (InetSocketAddress address : new InetSocketAddress[] {
			new InetSocketAddress(InetAddress.getByAddress("host", new byte[] {10, 0, 0, 1}), 80),
			new InetSocketAddress(InetAddress.getByAddress(new byte[] {10, 0, 0, 2}), 0),
			InetSocketAddress.createUnresolved("example.invalid", 443)}) {
			InetSocketAddress read = writeRead(address);
			assertEquals(address, read);
			assertEquals(address.isUnresolved(), read.isUnresolved());
			assertEquals(address.toString(), read.toString());
		}
	}

	static class FileSubclass extends File {
		public FileSubclass (String path) {
			super(path);
		}
	}

	@Test
	void testConcurrentHashMapKeySetView () {
		ConcurrentHashMap.KeySetView<Integer, Boolean> set = ConcurrentHashMap.newKeySet();
		set.add(12);
		kryo.register(ConcurrentHashMap.KeySetView.class);
		kryo.register(ConcurrentHashMap.class);
		roundTrip(9, set);
	}

	@Test
	void testConcurrentHashMapKeySetViewFromExistingMap () {
		ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();

		map.put("1", 1);
		map.put("2", 2);

		ConcurrentHashMap.KeySetView<String, Integer> set = map.keySet(4);

		kryo.register(ConcurrentHashMap.KeySetView.class);
		kryo.register(ConcurrentHashMap.class);
		roundTrip(13, set);
	}

	@Test
	void testEmptyConcurrentHashMapKeySetView () {
		ConcurrentHashMap.KeySetView set = ConcurrentHashMap.newKeySet();
		kryo.register(ConcurrentHashMap.KeySetView.class);
		kryo.register(ConcurrentHashMap.class);
		roundTrip(5, set);
	}

	@Test
	void testConcurrentHashMapKeySet () {
		ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
		map.put("1", 1);
		ConcurrentHashMap.KeySetView<String, Integer> set = map.keySet();

		kryo.register(ConcurrentHashMap.KeySetView.class);
		kryo.register(ConcurrentHashMap.class);
		roundTrip(9, set);
		assertNull(kryo.copy(set).getMappedValue());
	}

	@Test
	void testConcurrentHashMapKeySetViewCopy () {
		ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();

		map.put("1", 1);
		map.put("2", 2);

		ConcurrentHashMap.KeySetView<String, Integer> set = map.keySet(4);

		kryo.register(ConcurrentHashMap.KeySetView.class);
		kryo.register(ConcurrentHashMap.class);
		ConcurrentHashMap.KeySetView<String, Integer> copy = kryo.copy(set);
		assertTrue(set.containsAll(copy) && copy.containsAll(set));
		assertEquals(set.getMappedValue(), copy.getMappedValue());
	}

	@Test
	void testCalendar () {
		kryo.setRegistrationRequired(false);
		Calendar calendar = Calendar.getInstance();
		calendar.setTimeZone(TimeZone.getTimeZone("America/Los_Angeles"));
		calendar.set(1980, 7, 26, 12, 22, 46);
		roundTrip(64, calendar);
	}

	// A calendar is read with the class that was written, not with the calendar of the default locale.
	@SuppressWarnings("deprecation") // Locale.of needs Java 19.
	@Test
	void testCalendarClass () {
		kryo.setRegistrationRequired(false);
		Locale defaultLocale = Locale.getDefault();
		try {
			Calendar[] calendars = {new GregorianCalendar(TimeZone.getTimeZone("Asia/Bangkok")),
				Calendar.getInstance(TimeZone.getTimeZone("Asia/Bangkok"), new Locale("th", "TH")),
				Calendar.getInstance(TimeZone.getTimeZone("Asia/Tokyo"), new Locale("ja", "JP", "JP"))};
			assertEquals(3, Arrays.stream(calendars).map(Object::getClass).distinct().count());
			for (Locale locale : new Locale[] {new Locale("th", "TH"), new Locale("ja", "JP", "JP"), Locale.US}) {
				Locale.setDefault(locale);
				for (Calendar calendar : calendars) {
					calendar.setTimeInMillis(335967766000L);
					Calendar read = roundTrip(Integer.MIN_VALUE, calendar);
					assertEquals(calendar.getClass(), read.getClass());
					assertEquals(calendar.getTimeZone(), read.getTimeZone());
					assertEquals(calendar.get(Calendar.YEAR), read.get(Calendar.YEAR));
				}
			}
		} finally {
			Locale.setDefault(defaultLocale);
		}
	}

	@Test
	void testBitSet () {
		kryo.register(BitSet.class);
		BitSet set = BitSet.valueOf(new long[] {1L, 2L, 99999L, 2345678987654L});
		roundTrip(34, set);
	}

	@Test
	void testClassSerializer () {
		kryo.register(Class.class);
		kryo.register(ArrayList.class);
		kryo.register(void.class);
		kryo.setRegistrationRequired(false);
		final Output out = new Output(1024);

		kryo.writeObject(out, String.class);
		kryo.writeObject(out, Integer.class);
		kryo.writeObject(out, Short.class);
		kryo.writeObject(out, Long.class);
		kryo.writeObject(out, Double.class);
		kryo.writeObject(out, Float.class);
		kryo.writeObject(out, Boolean.class);
		kryo.writeObject(out, Character.class);
		kryo.writeObject(out, Void.class);

		kryo.writeObject(out, int.class);
		kryo.writeObject(out, short.class);
		kryo.writeObject(out, long.class);
		kryo.writeObject(out, double.class);
		kryo.writeObject(out, float.class);
		kryo.writeObject(out, boolean.class);
		kryo.writeObject(out, char.class);
		kryo.writeObject(out, void.class);
		kryo.writeObject(out, ArrayList.class);
		kryo.writeObject(out, TestEnum.class);
		kryo.writeObject(out, Enum.class);

		final Input in = new Input(out.getBuffer());

		assertEquals(String.class, kryo.readObject(in, Class.class));
		assertEquals(Integer.class, kryo.readObject(in, Class.class));
		assertEquals(Short.class, kryo.readObject(in, Class.class));
		assertEquals(Long.class, kryo.readObject(in, Class.class));
		assertEquals(Double.class, kryo.readObject(in, Class.class));
		assertEquals(Float.class, kryo.readObject(in, Class.class));
		assertEquals(Boolean.class, kryo.readObject(in, Class.class));
		assertEquals(Character.class, kryo.readObject(in, Class.class));
		assertEquals(Void.class, kryo.readObject(in, Class.class));
		assertEquals(int.class, kryo.readObject(in, Class.class));
		assertEquals(short.class, kryo.readObject(in, Class.class));
		assertEquals(long.class, kryo.readObject(in, Class.class));
		assertEquals(double.class, kryo.readObject(in, Class.class));
		assertEquals(float.class, kryo.readObject(in, Class.class));
		assertEquals(boolean.class, kryo.readObject(in, Class.class));
		assertEquals(char.class, kryo.readObject(in, Class.class));
		assertEquals(void.class, kryo.readObject(in, Class.class));
		assertEquals(ArrayList.class, kryo.readObject(in, Class.class));
		assertEquals(TestEnum.class, kryo.readObject(in, Class.class));
		assertEquals(Enum.class, kryo.readObject(in, Class.class));
	}

	@SuppressWarnings("deprecation") // Locale.of needs Java 19.
	@Test
	void testLocaleSerializer () {
		kryo.register(Locale.class);

		roundTrip(5, Locale.ENGLISH);
		roundTrip(6, Locale.US);
		roundTrip(6, Locale.SIMPLIFIED_CHINESE);
		roundTrip(5, new Locale("es"));
		roundTrip(16, new Locale("es", "ES", "\u00E1\u00E9\u00ED\u00F3\u00FA"));
	}

	@SuppressWarnings("deprecation") // Locale.of needs Java 19.
	@Test
	void testLocaleWithScriptOrExtensions () {
		kryo.register(Locale.class);

		roundTrip(12, new Locale.Builder().setLanguage("sr").setScript("Cyrl").setRegion("RS").build());
		roundTrip(25, new Locale.Builder().setLanguage("de").setScript("Latn").setRegion("DE").setExtension('u', "co-phonebk").build());
		roundTrip(21, Locale.forLanguageTag("en-US-u-ca-buddhist"));
		roundTrip(13, Locale.forLanguageTag("de-DE-x-foo"));
		// The variant makes the extensions of ja_JP_JP and th_TH_TH, so they are written like in Kryo 5.
		roundTrip(7, new Locale("ja", "JP", "JP"));
		roundTrip(7, new Locale("th", "TH", "TH"));
		// A language that looks like a language tag is not read as one.
		roundTrip(8, new Locale("en-US"));

		// Locales without a script are written like in Kryo 5.
		Output output = new Output(32);
		output.writeAscii("de");
		output.writeAscii("AT");
		output.writeString("");
		assertEquals(new Locale("de", "AT"), kryo.readObject(new Input(output.toBytes()), Locale.class));
	}

	// Language, country and variant don't include the script and extensions, so the default locale must not be read if it has a
	// script or extensions (#1523).
	@Test
	void testLocaleSerializerDefaultWithScriptOrExtensions () {
		kryo.register(Locale.class);

		Locale defaultLocale = Locale.getDefault();
		try {
			Locale.setDefault(Locale.forLanguageTag("zh-Hans-CN"));
			roundTrip(6, Locale.SIMPLIFIED_CHINESE);
			Locale.setDefault(Locale.forLanguageTag("en-US-u-ca-buddhist"));
			roundTrip(6, Locale.US);
		} finally {
			Locale.setDefault(defaultLocale);
		}
	}

	@Test
	void testCharset () {
		List<String> css = Arrays.asList("ISO-8859-1", "US-ASCII", "UTF-8", "UTF-16", "UTF-16BE", "UTF-16LE");

		for (String cs : css) {
			Charset charset = Charset.forName(cs);
			kryo.register(charset.getClass());
			int expectedLength = 1 + cs.length();
			roundTrip(expectedLength, charset);
		}

		kryo = new Kryo();
		kryo.setRegistrationRequired(false);
		kryo.setReferences(true);

		// The implementation classes differ between Java vendors and Android, so the name of Charset is written.
		for (String cs : css) {
			Charset charset = Charset.forName(cs);
			int expectedLength = 3 + Charset.class.getName().length() + cs.length();
			roundTrip(expectedLength, charset);
		}

		kryo = new Kryo();
		kryo.register(Charset.class);
		for (String cs : css)
			roundTrip(1 + cs.length(), Charset.forName(cs));
	}

	@Test
	void testTimeZone () {
		TimeZone timeZone = TimeZone.getTimeZone("Europe/Berlin");
		kryo.register(TimeZone.class);
		roundTrip(1 + timeZone.getID().length(), timeZone);

		// The implementation classes differ between Java vendors and Android, so the name of TimeZone is written.
		kryo = new Kryo();
		kryo.setRegistrationRequired(false);
		roundTrip(2 + TimeZone.class.getName().length() + timeZone.getID().length(), timeZone);
		assertEquals(TimeZone.class, kryo.getRegistration(timeZone.getClass()).getType());
	}

	// A time zone with an ID that TimeZone.getTimeZone doesn't know would be read as GMT, so it can't be written.
	@Test
	void testTimeZoneWithUnknownId () {
		kryo.register(TimeZone.class);
		kryo.register(SimpleTimeZone.class);
		TimeZone unknown = new SimpleTimeZone(3600000, "Custom/Zone");
		KryoException ex = assertThrows(KryoException.class, () -> kryo.writeObject(new Output(64), unknown));
		assertTrue(ex.getMessage().contains("\"Custom/Zone\""), ex.getMessage());
		kryo.setRegistrationRequired(false);
		Calendar calendar = Calendar.getInstance(unknown);
		assertThrows(KryoException.class, () -> kryo.writeClassAndObject(new Output(64), calendar));
		// Also a time zone of the class getTimeZone returns, whose ID was changed.
		TimeZone changed = TimeZone.getTimeZone("UTC");
		changed.setID("Custom/Zone");
		assertThrows(KryoException.class, () -> kryo.writeClassAndObject(new Output(64), changed));

		// Known and custom IDs of time zones of any class can be written.
		for (TimeZone timeZone : new TimeZone[] {new SimpleTimeZone(3600000, "GMT+01:00"), new SimpleTimeZone(0, "GMT"),
			new SimpleTimeZone(0, "UTC"), TimeZone.getTimeZone("GMT-08:00"), TimeZone.getTimeZone("Unknown/Zone")}) {
			Output output = new Output(64);
			kryo.writeClassAndObject(output, timeZone);
			TimeZone read = (TimeZone)kryo.readClassAndObject(new Input(output.toBytes()));
			assertEquals(timeZone.getID(), read.getID());
			assertTrue(read.hasSameRules(timeZone));
		}
	}

	@Test
	void testTimeZoneSubclass () {
		// Only the JDK implementation classes are read as the base class. An application subclass keeps its class, so its own
		// default serializer applies.
		kryo = new Kryo();
		kryo.setRegistrationRequired(false);
		kryo.addDefaultSerializer(CustomTimeZone.class, CustomTimeZoneSerializer.class);
		assertEquals(CustomTimeZone.class, kryo.getRegistration(CustomTimeZone.class).getType());
		roundTrip(2 + CustomTimeZone.class.getName().length() + 4, new CustomTimeZone(3600000));

		kryo = new Kryo();
		kryo.register(CustomTimeZone.class, new CustomTimeZoneSerializer());
		roundTrip(1 + 4, new CustomTimeZone(3600000));
	}

	@Test
	void testCharsetSubclass () {
		// Same for a Charset subclass: it keeps its class and its own default serializer, registered or by name.
		kryo = new Kryo();
		kryo.setRegistrationRequired(false);
		kryo.addDefaultSerializer(CustomCharset.class, CustomCharsetSerializer.class);
		assertEquals(CustomCharset.class, kryo.getRegistration(CustomCharset.class).getType());
		roundTrip(2 + CustomCharset.class.getName().length() + 4, new CustomCharset(3));

		kryo = new Kryo();
		kryo.register(CustomCharset.class, new CustomCharsetSerializer());
		roundTrip(1 + 4, new CustomCharset(3));
	}

	public static class CustomCharset extends Charset {
		private final int id;

		public CustomCharset (int id) {
			super("X-custom-" + id, null);
			this.id = id;
		}

		public boolean contains (Charset cs) {
			return false;
		}

		public CharsetDecoder newDecoder () {
			return StandardCharsets.UTF_8.newDecoder();
		}

		public CharsetEncoder newEncoder () {
			return StandardCharsets.UTF_8.newEncoder();
		}
	}

	public static class CustomCharsetSerializer extends Serializer<CustomCharset> {
		public CustomCharsetSerializer () {
			setImmutable(true);
		}

		public void write (Kryo kryo, Output output, CustomCharset charset) {
			output.writeInt(charset.id);
		}

		public CustomCharset read (Kryo kryo, Input input, Class<? extends CustomCharset> type) {
			return new CustomCharset(input.readInt());
		}
	}

	public static class CustomTimeZone extends TimeZone {
		private int offset;

		public CustomTimeZone (int offset) {
			this.offset = offset;
			setID("custom");
		}

		public int getOffset (int era, int year, int month, int day, int dayOfWeek, int milliseconds) {
			return offset;
		}

		public void setRawOffset (int offset) {
			this.offset = offset;
		}

		public int getRawOffset () {
			return offset;
		}

		public boolean useDaylightTime () {
			return false;
		}

		public boolean inDaylightTime (Date date) {
			return false;
		}

		public boolean equals (Object other) {
			return other instanceof CustomTimeZone && ((CustomTimeZone)other).offset == offset;
		}

		public int hashCode () {
			return offset;
		}
	}

	public static class CustomTimeZoneSerializer extends Serializer<CustomTimeZone> {
		public CustomTimeZoneSerializer () {
			setImmutable(true);
		}

		public void write (Kryo kryo, Output output, CustomTimeZone timeZone) {
			output.writeInt(timeZone.offset);
		}

		public CustomTimeZone read (Kryo kryo, Input input, Class<? extends CustomTimeZone> type) {
			return new CustomTimeZone(input.readInt());
		}
	}

	@Test
	void testArraysAsListDeepCopy () throws Exception {
		kryo.register(Arrays.asList().getClass());
		kryo.register(Date.class);

		List<Date> list = Arrays.asList(new Date(-1234567));
		List<Date> copiedList = kryo.copy(list);

		assertEquals(list, copiedList, "List copy should equal the original list");
		assertNotSame(list, copiedList, "List copy should be a different instance");
		assertEquals(copiedList.getClass(), list.getClass(), "Class of list copy should be the same as produced by Arrays.asList");
		assertEquals(list.get(0), copiedList.get(0), "List copy content should equal the original list content");
		assertNotSame(list.get(0), copiedList.get(0), "List copy content should be a different instance");
	}

	@Test
	void testURLSerializer () throws Exception {
		kryo.register(URL.class);

		roundTrip(42, URI.create("https://github.com/EsotericSoftware/kryo").toURL());
		roundTrip(78, URI.create("https://github.com:443/EsotericSoftware/kryo/pulls?utf8=%E2%9C%93&q=is%3Apr").toURL());
	}

	@Test
	void testURISerializer () throws Exception {
		kryo.register(URI.class);

		roundTrip(42, new URI("https://github.com/EsotericSoftware/kryo"));
		roundTrip(78, new URI("https://github.com:443/EsotericSoftware/kryo/pulls?utf8=%E2%9C%93&q=is%3Apr"));
	}

	@Test
	void testUUIDSerializer () {
		kryo.register(UUID.class);

		roundTrip(17, UUID.fromString("e58ed763-928c-4155-bee9-fdbaaadc15f3"));
	}

	@Test
	void testPatternSerializer () {
		kryo.register(Pattern.class);

		roundTrip(4, Pattern.compile(".", Pattern.DOTALL));
		roundTrip(4, Pattern.compile("."));
	}

	@Test
	void testAtomicBooleanSerializer () {
		kryo.register(AtomicBoolean.class);

		roundTrip(2, new AtomicBoolean(true));
		roundTrip(2, new AtomicBoolean(false));
	}

	@Test
	void testAtomicIntegerSerializer () {
		kryo.register(AtomicInteger.class);

		roundTrip(5, new AtomicInteger());
		roundTrip(5, new AtomicInteger(0));
		roundTrip(5, new AtomicInteger(1));
		roundTrip(5, new AtomicInteger(-1));
	}

	@Test
	void testAtomicLongSerializer () {
		kryo.register(AtomicLong.class);

		roundTrip(9, new AtomicLong());
		roundTrip(9, new AtomicLong(0));
		roundTrip(9, new AtomicLong(1));
		roundTrip(9, new AtomicLong(-1));
	}

	@Test
	void testAtomicReferenceSerializer () {
		kryo.register(AtomicReference.class);

		roundTrip(2, new AtomicReference<>());
		roundTrip(3, new AtomicReference<>(1L));
	}

	@Test
	void testAtomicReferenceCycle () {
		kryo.register(AtomicReference.class);
		kryo.setReferences(true);
		AtomicReference<Object> reference = new AtomicReference<>();
		reference.set(reference);

		Output output = new Output(64);
		kryo.writeObject(output, reference);
		AtomicReference<?> read = kryo.readObject(new Input(output.toBytes()), AtomicReference.class);
		assertSame(read, read.get());
		AtomicReference<?> copy = kryo.copy(reference);
		assertSame(copy, copy.get());
	}

	@Test
	void testTimestampSubclass () {
		kryo.register(TimestampSubclass.class);
		TimestampSubclass timestamp = new TimestampSubclass(1234567);
		timestamp.setNanos(123_456_789);

		assertSame(TimestampSubclass.class, roundTrip(8, timestamp).getClass());
		assertSame(TimestampSubclass.class, kryo.copy(timestamp).getClass());
	}

	@Test
	void testAtomicSubclasses () {
		kryo.register(AtomicBooleanSubclass.class);
		kryo.register(AtomicIntegerSubclass.class);
		kryo.register(AtomicLongSubclass.class);
		kryo.register(AtomicReferenceSubclass.class);
		AtomicBooleanSubclass atomicBoolean = new AtomicBooleanSubclass();
		atomicBoolean.set(true);
		AtomicIntegerSubclass atomicInteger = new AtomicIntegerSubclass();
		atomicInteger.set(1);
		AtomicLongSubclass atomicLong = new AtomicLongSubclass();
		atomicLong.set(1);
		AtomicReferenceSubclass atomicReference = new AtomicReferenceSubclass();
		atomicReference.set(1L);

		assertSame(AtomicBooleanSubclass.class, roundTrip(2, atomicBoolean).getClass());
		assertSame(AtomicIntegerSubclass.class, roundTrip(5, atomicInteger).getClass());
		assertSame(AtomicLongSubclass.class, roundTrip(9, atomicLong).getClass());
		assertSame(AtomicReferenceSubclass.class, roundTrip(3, atomicReference).getClass());
		assertSame(AtomicBooleanSubclass.class, kryo.copy(atomicBoolean).getClass());
		assertSame(AtomicIntegerSubclass.class, kryo.copy(atomicInteger).getClass());
		assertSame(AtomicLongSubclass.class, kryo.copy(atomicLong).getClass());
		assertSame(AtomicReferenceSubclass.class, kryo.copy(atomicReference).getClass());
	}

	@Test
	void testAtomicSubclassWithFields () {
		// The atomic serializers would lose the field, so the subclass uses the default serializer. It accesses the value field,
		// which needs --add-opens java.base/java.util.concurrent.atomic.
		kryo.register(Counter.class);
		assertSame(FieldSerializer.class, kryo.getSerializer(Counter.class).getClass());
		assertSame(AtomicIntegerSerializer.class, kryo.getDefaultSerializer(AtomicIntegerSubclass.class).getClass());
		Counter counter = new Counter();
		counter.name = "name";
		counter.set(1);
		Counter read = roundTrip(6, counter);
		assertEquals("name", read.name);
		assertEquals(1, read.get());
		Counter copy = kryo.copy(counter);
		assertEquals("name", copy.name);
		assertEquals(1, copy.get());
	}

	@Test
	void testMapEntry () {
		// FieldSerializer can't access the fields of these classes on Java 16+ without --add-opens java.base/java.util.
		kryo.register(Map.entry("", "").getClass());
		kryo.register(AbstractMap.SimpleEntry.class);
		kryo.register(AbstractMap.SimpleImmutableEntry.class);
		roundTrip(7, Map.entry("key", 1));
		roundTrip(7, new AbstractMap.SimpleEntry<>("key", 1));
		roundTrip(6, new AbstractMap.SimpleImmutableEntry<>("key", null));
	}

	@Test
	void testMapEntryGenerics () {
		// The key and value are written without their classes if the type arguments of the field are final, like FieldSerializer.
		kryo.register(Map.entry("", "").getClass());
		kryo.register(AbstractMap.SimpleEntry.class);
		kryo.register(EntryHolder.class);
		roundTrip(13, new EntryHolder(Map.entry("key", 1), new AbstractMap.SimpleEntry<>("key", 1)));
		roundTrip(12, new EntryHolder(Map.entry("key", 1), new AbstractMap.SimpleEntry<>("key", null)));
	}

	@Test
	void testMapEntryReferences () {
		// The value of a mutable entry can reference the entry.
		kryo.setReferences(true);
		kryo.register(AbstractMap.SimpleEntry.class);
		kryo.register(ArrayList.class);
		AbstractMap.SimpleEntry<String, List> entry = new AbstractMap.SimpleEntry<>("key", new ArrayList());
		entry.getValue().add(entry);
		Output output = new Output(32);
		kryo.writeObject(output, entry);
		AbstractMap.SimpleEntry<String, List> read = kryo.readObject(new Input(output.toBytes()), AbstractMap.SimpleEntry.class);
		assertEquals("key", read.getKey());
		assertSame(read, read.getValue().get(0));
		AbstractMap.SimpleEntry<String, List> copy = kryo.copy(entry);
		assertNotSame(entry, copy);
		assertSame(copy, copy.getValue().get(0));
	}

	protected void doAssertEquals(Object object1, Object object2) {
		if (object1 instanceof PriorityQueue && object2 instanceof PriorityQueue) {
			final PriorityQueue q1 = (PriorityQueue) object1;
			final PriorityQueue q2 = (PriorityQueue) object2;
			super.doAssertEquals(q1.peek(), q2.peek());
			super.doAssertEquals(q1.toArray(), q2.toArray());
		} else if (object1 instanceof Pattern && object2 instanceof Pattern) {
			final Pattern q1 = (Pattern)object1;
			final Pattern q2 = (Pattern)object2;
			super.doAssertEquals(q1.pattern(), q2.pattern());
			super.doAssertEquals(q1.flags(), q2.flags());
		} else if (object1 instanceof AtomicBoolean && object2 instanceof AtomicBoolean) {
			super.doAssertEquals(((AtomicBoolean)object1).get(), ((AtomicBoolean)object2).get());
		} else if (object1 instanceof AtomicInteger && object2 instanceof AtomicInteger) {
			super.doAssertEquals(((AtomicInteger)object1).get(), ((AtomicInteger)object2).get());
		} else if (object1 instanceof AtomicLong && object2 instanceof AtomicLong) {
			super.doAssertEquals(((AtomicLong)object1).get(), ((AtomicLong)object2).get());
		} else if (object1 instanceof AtomicReference && object2 instanceof AtomicReference) {
			super.doAssertEquals(((AtomicReference)object1).get(), ((AtomicReference)object2).get());
		} else {
			super.doAssertEquals(object1, object2);
		}
	}

	public enum TestEnum {
		a, b, c
	}

	public enum TestEnumWithMethods {
		a {
		},
		b {
		},
		c {
		}
	}

	static class BigDecimalSubclass extends BigDecimal {
		public BigDecimalSubclass (BigInteger unscaledVal, int scale) {
			super(unscaledVal, scale);
		}

		public BigDecimalSubclass (String val) {
			super(val);
		}
	}

	static class BigIntegerSubclass extends BigInteger {
		public BigIntegerSubclass (byte[] val) {
			super(val);
		}

		public BigIntegerSubclass (String val) {
			super(val);
		}
	}

	static class PriorityQueueSubclass extends PriorityQueue {
		public PriorityQueueSubclass() {
		}

		public PriorityQueueSubclass(int initialCapacity, Comparator comparator) {
			super(initialCapacity, comparator);
		}
	}

	static class TimestampSubclass extends java.sql.Timestamp {
		public TimestampSubclass (long time) {
			super(time);
		}
	}

	static class AtomicBooleanSubclass extends AtomicBoolean {
	}

	static class AtomicIntegerSubclass extends AtomicInteger {
	}

	static class AtomicLongSubclass extends AtomicLong {
	}

	static class Counter extends AtomicInteger {
		String name;

		public boolean equals (Object obj) {
			return obj instanceof Counter other && get() == other.get() && Objects.equals(name, other.name);
		}
	}

	static class AtomicReferenceSubclass extends AtomicReference<Object> {
	}

	record EntryHolder (Map.Entry<String, Integer> typed, Map.Entry<String, Object> keyTyped) {
	}

	static class IntegerComparator implements Comparator<Integer> {
		public int compare(Integer o1, Integer o2) {
			return o2 - o1;
		}
	}
}
