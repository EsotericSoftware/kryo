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

import static com.esotericsoftware.kryo.Kryo.*;
import static com.esotericsoftware.kryo.util.Util.*;
import static java.lang.Long.numberOfLeadingZeros;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.Kryo.Format;
import com.esotericsoftware.kryo.KryoException;
import com.esotericsoftware.kryo.KryoSerializable;
import com.esotericsoftware.kryo.Registration;
import com.esotericsoftware.kryo.Serializer;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;
import com.esotericsoftware.kryo.util.Generics;
import com.esotericsoftware.kryo.util.Generics.GenericType;
import com.esotericsoftware.kryo.util.IgnoreAndroid;
import com.esotericsoftware.kryo.util.Null;

import java.io.File;
import java.lang.reflect.Constructor;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Calendar;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Currency;
import java.util.Date;
import java.util.EnumSet;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TimeZone;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentHashMap.KeySetView;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.regex.Pattern;

/** Contains many serializer classes that are provided by {@link Kryo#addDefaultSerializer(Class, Class) default}.
 * @author Nathan Sweet */
public class DefaultSerializers {
	public static class VoidSerializer extends ImmutableSerializer {
		public void write (Kryo kryo, Output output, Object object) {
		}

		public Object read (Kryo kryo, Input input, Class type) {
			return null;
		}
	}

	public static class BooleanSerializer extends ImmutableSerializer<Boolean> {
		public void write (Kryo kryo, Output output, Boolean object) {
			output.writeBoolean(object);
		}

		public Boolean read (Kryo kryo, Input input, Class<? extends Boolean> type) {
			return input.readBoolean();
		}
	}

	public static class ByteSerializer extends ImmutableSerializer<Byte> {
		public void write (Kryo kryo, Output output, Byte object) {
			output.writeByte(object);
		}

		public Byte read (Kryo kryo, Input input, Class<? extends Byte> type) {
			return input.readByte();
		}
	}

	public static class CharSerializer extends ImmutableSerializer<Character> {
		public void write (Kryo kryo, Output output, Character object) {
			output.writeChar(object);
		}

		public Character read (Kryo kryo, Input input, Class<? extends Character> type) {
			return input.readChar();
		}
	}

	public static class ShortSerializer extends ImmutableSerializer<Short> {
		public void write (Kryo kryo, Output output, Short object) {
			output.writeShort(object);
		}

		public Short read (Kryo kryo, Input input, Class<? extends Short> type) {
			return input.readShort();
		}
	}

	public static class IntSerializer extends ImmutableSerializer<Integer> {
		public void write (Kryo kryo, Output output, Integer object) {
			output.writeInt(object, false);
		}

		public Integer read (Kryo kryo, Input input, Class<? extends Integer> type) {
			return input.readInt(false);
		}
	}

	public static class LongSerializer extends ImmutableSerializer<Long> {
		public void write (Kryo kryo, Output output, Long object) {
			output.writeVarLong(object, false);
		}

		public Long read (Kryo kryo, Input input, Class<? extends Long> type) {
			return input.readVarLong(false);
		}
	}

	public static class FloatSerializer extends ImmutableSerializer<Float> {
		public void write (Kryo kryo, Output output, Float object) {
			output.writeFloat(object);
		}

		public Float read (Kryo kryo, Input input, Class<? extends Float> type) {
			return input.readFloat();
		}
	}

	public static class DoubleSerializer extends ImmutableSerializer<Double> {
		public void write (Kryo kryo, Output output, Double object) {
			output.writeDouble(object);
		}

		public Double read (Kryo kryo, Input input, Class<? extends Double> type) {
			return input.readDouble();
		}
	}

	/** @see Output#writeString(String) */
	public static class StringSerializer extends ImmutableSerializer<String> {
		{
			setAcceptsNull(true);
		}

		public void write (Kryo kryo, Output output, String object) {
			output.writeString(object);
		}

		public String read (Kryo kryo, Input input, Class<? extends String> type) {
			return input.readString();
		}
	}

	/** Serializer for {@link BigInteger} and any subclass.
	 * @author Tumi {@literal <serverperformance@gmail.com>} (enhacements) */
	public static class BigIntegerSerializer extends ImmutableSerializer<BigInteger> {
		{
			setAcceptsNull(true);
		}

		public void write (Kryo kryo, Output output, BigInteger object) {
			if (object == null) {
				output.writeByte(NULL);
				return;
			}
			// fast-path optimizations for BigInteger.ZERO constant
			if (object == BigInteger.ZERO) {
				output.writeByte(2);
				output.writeByte(0);
				return;
			}
			// default behaviour
			byte[] bytes = object.toByteArray();
			output.writeVarInt(bytes.length + 1, true);
			output.writeBytes(bytes);
		}

		public BigInteger read (Kryo kryo, Input input, Class<? extends BigInteger> type) {
			int length = input.readVarInt(true);
			if (length == NULL) return null;
			if (length < 0) throw new KryoException("Declared size is negative: " + (length - 1L));
			byte[] bytes = input.readBytes(length - 1);
			if (type != BigInteger.class && type != null) {
				// Use reflection for subclasses.
				return newBigIntegerSubclass(type, bytes);
			}
			if (length == 2) {
				// Fast-path optimizations for BigInteger constants.
				switch (bytes[0]) {
				case 0:
					return BigInteger.ZERO;
				case 1:
					return BigInteger.ONE;
				case 10:
					return BigInteger.TEN;
				}
			}
			return new BigInteger(bytes);
		}

		private static BigInteger newBigIntegerSubclass (Class<? extends BigInteger> type, byte[] bytes) {
			try {
				Constructor<? extends BigInteger> constructor = type.getConstructor(byte[].class);
				try {
					constructor.setAccessible(true);
				} catch (SecurityException ignored) {
				}
				return constructor.newInstance(bytes);
			} catch (Exception ex) {
				throw new KryoException(ex);
			}
		}
	}

	/** Serializer for {@link BigDecimal} and any subclass.
	 * @author Tumi {@literal <serverperformance@gmail.com>} (enhacements) */
	public static class BigDecimalSerializer extends ImmutableSerializer<BigDecimal> {
		{
			setAcceptsNull(true);
		}

		public void write (Kryo kryo, Output output, BigDecimal object) {
			if (object == null) {
				output.writeByte(NULL);
				return;
			}
			if (object == BigDecimal.ZERO) {
				output.writeVarInt(2, true);
				output.writeByte((byte)0);
				output.writeInt(0, false);
				return;
			}
			if (object == BigDecimal.ONE) {
				output.writeVarInt(2, true);
				output.writeByte((byte)1);
				output.writeInt(0, false);
				return;
			}

			BigInteger unscaledBig = null; // avoid getting it from BigDecimal, as non-inflated BigDecimal will have to create it
			boolean compactForm = object.precision() < 19; // less than nineteen decimal digits for sure fits in a long
			if (!compactForm) {
				unscaledBig = object.unscaledValue(); // get and remember for possible use in non-compact form
				compactForm = unscaledBig.bitLength() <= 63; // check exactly if unscaled value will fit in a long
			}

			if (!compactForm) {
				byte[] bytes = unscaledBig.toByteArray();
				output.writeVarInt(bytes.length + 1, true);
				output.writeBytes(bytes);
			} else {
				// Best way to get unscaled long value without creating unscaled BigInteger on the way
				long unscaledLong = object.scaleByPowerOfTen(object.scale()).longValue();
				writeUnscaledLong(output, unscaledLong);
			}

			output.writeInt(object.scale(), false);
		}

		// compatible with writing unscaled value represented as BigInteger's bytes
		private static void writeUnscaledLong (Output output, long unscaledLong) {
			int insignificantBits = unscaledLong >= 0
				? numberOfLeadingZeros(unscaledLong)
				: numberOfLeadingZeros(~unscaledLong);
			int significantBits = (64 - insignificantBits) + 1; // one more bit is for the sign
			int length = (significantBits + (8 - 1)) >> 3; // how many bytes are needed (rounded up)

			output.writeByte(length + 1);
			output.writeLong(unscaledLong, length);
		}

		public BigDecimal read (Kryo kryo, Input input, Class<? extends BigDecimal> type) {
			BigInteger unscaledBig = null;
			long unscaledLong = 0;

			int length = input.readVarInt(true);
			if (length == NULL) return null;
			if (length < 0) throw new KryoException("Declared size is negative: " + (length - 1L));
			length--;

			if (length > 8) {
				byte[] bytes = input.readBytes(length);
				unscaledBig = new BigInteger(bytes);
			} else {
				unscaledLong = input.readLong(length);
			}

			int scale = input.readInt(false);
			if (type != BigDecimal.class && type != null) {
				// For subclasses, use reflection
				return newBigDecimalSubclass(type, unscaledBig != null ? unscaledBig : BigInteger.valueOf(unscaledLong), scale);
			} else {
				// For BigDecimal, if possible use factory methods to avoid instantiating BigInteger
				if (unscaledBig != null) {
					return new BigDecimal(unscaledBig, scale);
				} else {
					if (scale == 0) {
						if (unscaledLong == 0) return BigDecimal.ZERO;
						if (unscaledLong == 1) return BigDecimal.ONE;
					}
					return BigDecimal.valueOf(unscaledLong, scale);
				}
			}
		}

		private static BigDecimal newBigDecimalSubclass (Class<? extends BigDecimal> type, BigInteger unscaledValue, int scale) {
			try {
				Constructor<? extends BigDecimal> constructor = type.getConstructor(BigInteger.class, int.class);
				try {
					constructor.setAccessible(true);
				} catch (SecurityException ignored) {
				}
				return constructor.newInstance(unscaledValue, scale);
			} catch (Exception ex) {
				throw new KryoException(ex);
			}
		}
	}

	/** Serializer for {@link Class}. A class that Kryo serializes as another class is read as that class, see
	 * {@link Kryo#getRegistration(Class)}: the class of an enum constant with a body is read as its enum, and the unregistered
	 * implementation classes of enum sets, charsets and time zones as {@link EnumSet}, {@link Charset} and {@link TimeZone}. */
	public static class ClassSerializer extends ImmutableSerializer<Class> {
		{
			setAcceptsNull(true);
		}

		public void write (Kryo kryo, Output output, Class type) {
			kryo.writeClass(output, type);
			if (type != null && (type.isPrimitive() || isWrapperClass(type))) output.writeBoolean(type.isPrimitive());
		}

		public Class read (Kryo kryo, Input input, Class<? extends Class> ignored) {
			Registration registration = kryo.readClass(input);
			if (registration == null) return null;
			Class type = registration.getType();
			if (!type.isPrimitive() || input.readBoolean()) return type;
			return getWrapperClass(type);
		}
	}

	/** Serializer for {@link Date}, {@link java.sql.Date}, {@link Time}, {@link Timestamp} and any other subclass.
	 * @author Tumi {@literal <serverperformance@gmail.com>} */
	public static class DateSerializer extends Serializer<Date> {
		private Class<? extends Date> constructorType;
		private Constructor<? extends Date> constructor;

		private Date create (Kryo kryo, Class<? extends Date> type, long time) throws KryoException {
			if (type == Date.class || type == null) {
				return new Date(time);
			}
			// Other types, eg java.sql.Date, Time and Timestamp, are created with reflection, so this class can be loaded without
			// java.sql, which is not available in named modules that don't require it.
			try {
				// Try to avoid invoking the no-args constructor
				// (which is expected to initialize the instance with the current time)
				if (type != constructorType) {
					constructor = type.getConstructor(long.class);
					try {
						constructor.setAccessible(true);
					} catch (SecurityException ignored) {
					}
					constructorType = type;
				}
				return constructor.newInstance(time);
			} catch (Exception ex) {
				// default strategy
				Date d = kryo.newInstance(type);
				d.setTime(time);
				return d;
			}
		}

		public void write (Kryo kryo, Output output, Date object) {
			output.writeVarLong(object.getTime(), true);
		}

		public Date read (Kryo kryo, Input input, Class<? extends Date> type) {
			return create(kryo, type, input.readVarLong(true));
		}

		public Date copy (Kryo kryo, Date original) {
			return create(kryo, original.getClass(), original.getTime());
		}
	}

	/** Serializer for {@link java.sql.Date}, which creates it without reflection, so it needs no metadata in a GraalVM native
	 * image. Subclasses are created like by {@link DateSerializer}. */
	public static class SqlDateSerializer extends DateSerializer {
		public Date read (Kryo kryo, Input input, Class<? extends Date> type) {
			if (type == java.sql.Date.class) return new java.sql.Date(input.readVarLong(true));
			return super.read(kryo, input, type);
		}

		public Date copy (Kryo kryo, Date original) {
			if (original.getClass() == java.sql.Date.class) return new java.sql.Date(original.getTime());
			return super.copy(kryo, original);
		}
	}

	/** Serializer for {@link java.sql.Time}, which creates it without reflection, so it needs no metadata in a GraalVM native
	 * image. Subclasses are created like by {@link DateSerializer}. */
	public static class SqlTimeSerializer extends DateSerializer {
		public Date read (Kryo kryo, Input input, Class<? extends Date> type) {
			if (type == java.sql.Time.class) return new java.sql.Time(input.readVarLong(true));
			return super.read(kryo, input, type);
		}

		public Date copy (Kryo kryo, Date original) {
			if (original.getClass() == java.sql.Time.class) return new java.sql.Time(original.getTime());
			return super.copy(kryo, original);
		}
	}

	/** Serializer for {@link Timestamp} which preserves the nanoseconds field. */
	public static class TimestampSerializer extends Serializer<Timestamp> {
		public void write (Kryo kryo, Output output, Timestamp object) {
			output.writeVarLong(integralTimeComponent(object), true);
			output.writeVarInt(object.getNanos(), true);
		}

		public Timestamp read (Kryo kryo, Input input, Class<? extends Timestamp> type) {
			return create(kryo, type, input.readVarLong(true), input.readVarInt(true));
		}

		public Timestamp copy (Kryo kryo, Timestamp original) {
			return create(kryo, original.getClass(), integralTimeComponent(original), original.getNanos());
		}

		private long integralTimeComponent (Timestamp object) {
			return object.getTime() - (object.getNanos() / 1_000_000);
		}

		private Timestamp create (Kryo kryo, Class<? extends Timestamp> type, long time, int nanos) {
			Timestamp t = newTimestamp(kryo, type, time);
			t.setNanos(nanos);
			return t;
		}

		private Timestamp newTimestamp (Kryo kryo, Class<? extends Timestamp> type, long time) {
			if (type == Timestamp.class || type == null) return new Timestamp(time);
			// Use reflection for subclasses.
			try {
				Constructor<? extends Timestamp> constructor = type.getConstructor(long.class);
				try {
					constructor.setAccessible(true);
				} catch (SecurityException ignored) {
				}
				return constructor.newInstance(time);
			} catch (Exception ex) {
				Timestamp t = kryo.newInstance(type);
				t.setTime(time);
				return t;
			}
		}
	}

	public static class EnumSerializer extends ImmutableSerializer<Enum> {
		{
			setAcceptsNull(true);
		}

		private final Class<? extends Enum> type;
		private Object[] enumConstants;

		public EnumSerializer (Class<? extends Enum> type) {
			this.type = type;
			enumConstants = type.getEnumConstants();
			// We allow the serialization of the (abstract!) Enum.class (instead of an actual "user" enum),
			// which also creates an EnumSerializer instance during Kryo.writeClass with the following trace:
			// ClassSerializer.write -> Kryo.writeClass -> DefaultClassResolver.writeClass
			// -> Kryo.getDefaultSerializer -> ReflectionSerializerFactory.makeSerializer(kryo, EnumSerializer, Enum.class)
			// This EnumSerializer instance is expected to be never called for write/read.
			if (enumConstants == null && !Enum.class.equals(type))
				throw new IllegalArgumentException("The type must be an enum: " + type);
		}

		public void write (Kryo kryo, Output output, Enum object) {
			if (object == null) {
				output.writeVarInt(NULL, true);
				return;
			}
			output.writeVarInt(object.ordinal() + 1, true);
		}

		public Enum read (Kryo kryo, Input input, Class<? extends Enum> ignored) {
			int ordinal = input.readVarInt(true);
			if (ordinal == NULL) return null;
			ordinal--;
			if (ordinal < 0 || ordinal > enumConstants.length - 1)
				throw new KryoException("Invalid ordinal for enum \"" + type.getName() + "\": " + ordinal);
			Object constant = enumConstants[ordinal];
			return (Enum)constant;
		}
	}

	public static class EnumSetSerializer extends Serializer<EnumSet> {
		public void write (Kryo kryo, Output output, EnumSet object) {
			Serializer serializer;
			if (object.isEmpty()) {
				EnumSet tmp = EnumSet.complementOf(object);
				// For an enum without constants, the element type is only in the serialized form of the set.
				Class elementType = tmp.isEmpty() ? EnumMapSerializer.enumType(object) : tmp.iterator().next().getClass();
				serializer = kryo.writeClass(output, elementType).getSerializer();
			} else {
				serializer = kryo.writeClass(output, object.iterator().next().getClass()).getSerializer();
			}
			output.writeVarInt(object.size(), true);
			for (Object element : object)
				serializer.write(kryo, output, element);
		}

		public EnumSet read (Kryo kryo, Input input, Class<? extends EnumSet> type) {
			Registration registration = kryo.readClass(input);
			if (registration == null || !registration.getType().isEnum())
				throw new KryoException(
					"Invalid EnumSet element type: " + (registration == null ? null : registration.getType().getName()));
			Class enumType = registration.getType();
			EnumSet object = EnumSet.noneOf(enumType);
			Serializer serializer = registration.getSerializer();
			int length = input.validateArrayLength(input.readVarInt(true), 0); // A custom enum serializer may read 0 bytes.
			for (int i = 0; i < length; i++) {
				Object element = serializer.read(kryo, input, enumType);
				if (element == null) throw new KryoException("Invalid EnumSet element for enum \"" + enumType.getName() + "\": null");
				object.add(element);
			}
			return object;
		}

		public EnumSet copy (Kryo kryo, EnumSet original) {
			return EnumSet.copyOf(original);
		}
	}

	/** @author <a href="mailto:martin.grotzke@javakaffee.de">Martin Grotzke</a> */
	public static class CurrencySerializer extends ImmutableSerializer<Currency> {
		{
			setAcceptsNull(true);
		}

		public void write (Kryo kryo, Output output, Currency object) {
			output.writeString(object == null ? null : object.getCurrencyCode());
		}

		public Currency read (Kryo kryo, Input input, Class<? extends Currency> type) {
			String currencyCode = input.readString();
			if (currencyCode == null) return null;
			return Currency.getInstance(currencyCode);
		}
	}

	/** @author <a href="mailto:martin.grotzke@javakaffee.de">Martin Grotzke</a> */
	public static class StringBufferSerializer extends Serializer<StringBuffer> {
		{
			setAcceptsNull(true);
		}

		public void write (Kryo kryo, Output output, StringBuffer object) {
			output.writeString(object == null ? null : object.toString());
		}

		public StringBuffer read (Kryo kryo, Input input, Class<? extends StringBuffer> type) {
			String value = input.readString();
			if (value == null) return null;
			return new StringBuffer(value);
		}

		public StringBuffer copy (Kryo kryo, StringBuffer original) {
			return new StringBuffer(original);
		}
	}

	/** @author <a href="mailto:martin.grotzke@javakaffee.de">Martin Grotzke</a> */
	public static class StringBuilderSerializer extends Serializer<StringBuilder> {
		{
			setAcceptsNull(true);
		}

		public void write (Kryo kryo, Output output, StringBuilder object) {
			output.writeString(object == null ? null : object.toString());
		}

		public StringBuilder read (Kryo kryo, Input input, Class<? extends StringBuilder> type) {
			return input.readStringBuilder();
		}

		public StringBuilder copy (Kryo kryo, StringBuilder original) {
			return new StringBuilder(original);
		}
	}

	public static class KryoSerializableSerializer extends Serializer<KryoSerializable> {
		public void write (Kryo kryo, Output output, KryoSerializable object) {
			object.write(kryo, output);
		}

		public KryoSerializable read (Kryo kryo, Input input, Class<? extends KryoSerializable> type) {
			KryoSerializable object = kryo.newInstance(type);
			kryo.reference(object);
			object.read(kryo, input);
			return object;
		}
	}

	/** Serializer for lists created via {@link Collections#emptyList()} or that were just assigned the
	 * {@link Collections#EMPTY_LIST}.
	 * @author <a href="mailto:martin.grotzke@javakaffee.de">Martin Grotzke</a> */
	public static class CollectionsEmptyListSerializer extends ImmutableSerializer<Collection> {
		public void write (Kryo kryo, Output output, Collection object) {
		}

		public Collection read (Kryo kryo, Input input, Class<? extends Collection> type) {
			return Collections.EMPTY_LIST;
		}
	}

	/** Serializer for maps created via {@link Collections#emptyMap()} or that were just assigned the
	 * {@link Collections#EMPTY_MAP}.
	 * @author <a href="mailto:martin.grotzke@javakaffee.de">Martin Grotzke</a> */
	public static class CollectionsEmptyMapSerializer extends ImmutableSerializer<Map> {
		public void write (Kryo kryo, Output output, Map object) {
		}

		public Map read (Kryo kryo, Input input, Class<? extends Map> type) {
			return Collections.EMPTY_MAP;
		}
	}

	/** Serializer for sets created via {@link Collections#emptySet()} or that were just assigned the
	 * {@link Collections#EMPTY_SET}.
	 * @author <a href="mailto:martin.grotzke@javakaffee.de">Martin Grotzke</a> */
	public static class CollectionsEmptySetSerializer extends ImmutableSerializer<Set> {
		public void write (Kryo kryo, Output output, Set object) {
		}

		public Set read (Kryo kryo, Input input, Class<? extends Set> type) {
			return Collections.EMPTY_SET;
		}
	}

	/** Serializer for lists created via {@link Collections#singletonList(Object)}.
	 * @author <a href="mailto:martin.grotzke@javakaffee.de">Martin Grotzke</a> */
	public static class CollectionsSingletonListSerializer extends Serializer<List> {
		public void write (Kryo kryo, Output output, List object) {
			kryo.writeClassAndObject(output, object.get(0));
		}

		public List read (Kryo kryo, Input input, Class<? extends List> type) {
			return Collections.singletonList(kryo.readClassAndObject(input));
		}

		public List copy (Kryo kryo, List original) {
			return Collections.singletonList(kryo.copy(original.get(0)));
		}
	}

	/** Serializer for maps created via {@link Collections#singletonMap(Object, Object)}.
	 * @author <a href="mailto:martin.grotzke@javakaffee.de">Martin Grotzke</a> */
	public static class CollectionsSingletonMapSerializer extends Serializer<Map> {
		public void write (Kryo kryo, Output output, Map object) {
			Entry entry = (Entry)object.entrySet().iterator().next();
			kryo.writeClassAndObject(output, entry.getKey());
			kryo.writeClassAndObject(output, entry.getValue());
		}

		public Map read (Kryo kryo, Input input, Class<? extends Map> type) {
			Object key = kryo.readClassAndObject(input);
			Object value = kryo.readClassAndObject(input);
			return Collections.singletonMap(key, value);
		}

		public Map copy (Kryo kryo, Map original) {
			Entry entry = (Entry)original.entrySet().iterator().next();
			return Collections.singletonMap(kryo.copy(entry.getKey()), kryo.copy(entry.getValue()));
		}
	}

	/** Serializer for sets created via {@link Collections#singleton(Object)}.
	 * @author <a href="mailto:martin.grotzke@javakaffee.de">Martin Grotzke</a> */
	public static class CollectionsSingletonSetSerializer extends Serializer<Set> {
		public void write (Kryo kryo, Output output, Set object) {
			kryo.writeClassAndObject(output, object.iterator().next());
		}

		public Set read (Kryo kryo, Input input, Class<? extends Set> type) {
			return Collections.singleton(kryo.readClassAndObject(input));
		}

		public Set copy (Kryo kryo, Set original) {
			return Collections.singleton(kryo.copy(original.iterator().next()));
		}
	}

	/** Serializer for {@link TimeZone}, which writes the ID and reads the time zone with {@link TimeZone#getTimeZone(String)}.
	 * Assumes the timezones are immutable. Writing a time zone with an ID that {@code getTimeZone} doesn't know, eg a
	 * {@link java.util.SimpleTimeZone} with a custom ID, throws an exception, because it would be read as GMT. With the Kryo 5
	 * format, it is written like Kryo 5 did.
	 * @author Tumi {@literal <serverperformance@gmail.com>} */
	public static class TimeZoneSerializer extends ImmutableSerializer<TimeZone> {
		/** The IDs {@link TimeZone#getTimeZone(String)} knows, so each is looked up once. Static, because the serializer is
		 * stateless and may be shared by Kryo instances. Unknown IDs are not added. */
		private static final Set<String> knownIds = ConcurrentHashMap.newKeySet();

		public void write (Kryo kryo, Output output, TimeZone object) {
			String id = object.getID(); // Of any time zone, also of one returned by getTimeZone, whose ID can be set.
			if (!knownIds.contains(id) && kryo.getFormat() != Format.KRYO5) {
				// getTimeZone returns GMT for an unknown ID.
				if (!id.equals("GMT") && TimeZone.getTimeZone(id).getID().equals("GMT")) {
					throw new KryoException("Unable to write the time zone " + className(object.getClass()) + " with the ID \"" + id
						+ "\": TimeZone.getTimeZone doesn't know the ID and would read it as GMT. Use a known ID or a custom ID like "
						+ "GMT+01:00, or register a serializer for the time zone.");
				}
				knownIds.add(id);
			}
			output.writeString(id);
		}

		public TimeZone read (Kryo kryo, Input input, Class<? extends TimeZone> type) {
			return TimeZone.getTimeZone(input.readString());
		}
	}

	/** Serializer for {@link GregorianCalendar}, java.util.JapaneseImperialCalendar, and sun.util.BuddhistCalendar.
	 * @author Tumi {@literal <serverperformance@gmail.com>} */
	public static class CalendarSerializer extends Serializer<Calendar> {
		// The default value of gregorianCutover.
		private static final long DEFAULT_GREGORIAN_CUTOVER = -12219292800000L;

		TimeZoneSerializer timeZoneSerializer = new TimeZoneSerializer();

		public void write (Kryo kryo, Output output, Calendar object) {
			timeZoneSerializer.write(kryo, output, object.getTimeZone()); // can't be null
			output.writeVarLong(object.getTimeInMillis(), true);
			output.writeBoolean(object.isLenient());
			output.writeInt(object.getFirstDayOfWeek(), true);
			output.writeInt(object.getMinimalDaysInFirstWeek(), true);
			if (object instanceof GregorianCalendar)
				output.writeVarLong(((GregorianCalendar)object).getGregorianChange().getTime(), false);
			else
				output.writeVarLong(DEFAULT_GREGORIAN_CUTOVER, false);
		}

		public Calendar read (Kryo kryo, Input input, Class<? extends Calendar> type) {
			Calendar result = create(type, timeZoneSerializer.read(kryo, input, TimeZone.class));
			result.setTimeInMillis(input.readVarLong(true));
			result.setLenient(input.readBoolean());
			result.setFirstDayOfWeek(input.readInt(true));
			result.setMinimalDaysInFirstWeek(input.readInt(true));
			long gregorianChange = input.readVarLong(false);
			if (gregorianChange != DEFAULT_GREGORIAN_CUTOVER)
				if (result instanceof GregorianCalendar) ((GregorianCalendar)result).setGregorianChange(new Date(gregorianChange));
			return result;
		}

		/** Creates a calendar of the class that was written. {@link Calendar#getInstance(TimeZone)} returns the calendar of the
		 * default locale, eg a BuddhistCalendar for th_TH. */
		private Calendar create (Class<? extends Calendar> type, TimeZone timeZone) {
			if (type == GregorianCalendar.class) return new GregorianCalendar(timeZone);
			String calendarType = switch (type.getName()) {
			case "sun.util.BuddhistCalendar" -> "buddhist";
			case "java.util.JapaneseImperialCalendar" -> "japanese";
			default -> null;
			};
			if (calendarType == null) return Calendar.getInstance(timeZone);
			return new Calendar.Builder().setCalendarType(calendarType).setTimeZone(timeZone).build();
		}

		public Calendar copy (Kryo kryo, Calendar original) {
			return (Calendar)original.clone();
		}
	}

	/** Serializer for {@link TreeMap} and any subclass.
	 * @author Tumi {@literal <serverperformance@gmail.com>} (enhacements) */
	public static class TreeMapSerializer extends MapSerializer<TreeMap> {
		protected void writeHeader (Kryo kryo, Output output, TreeMap treeSet) {
			kryo.writeClassAndObject(output, treeSet.comparator());
		}

		protected TreeMap create (Kryo kryo, Input input, Class<? extends TreeMap> type, int size) {
			return createTreeMap(kryo, type, (Comparator)kryo.readClassAndObject(input));
		}

		protected TreeMap createCopy (Kryo kryo, TreeMap original) {
			return createTreeMap(kryo, original.getClass(), original.comparator());
		}

		private TreeMap createTreeMap (Kryo kryo, Class<? extends TreeMap> type, Comparator comparator) {
			if (type == TreeMap.class || type == null) return new TreeMap(comparator);
			return newInstance(kryo, type, new Class[] {Comparator.class}, comparator); // Subclass.
		}
	}

	/** Serializer for {@link ConcurrentSkipListMap} and any subclass.
	 * @author Mr14huashao {@literal <mr11huashao@gmail.com>} (enhacements) */
	public static class ConcurrentSkipListMapSerializer extends MapSerializer<ConcurrentSkipListMap> {
		@Override
		protected void writeHeader (Kryo kryo, Output output, ConcurrentSkipListMap concurrentSkipListMap) {
			kryo.writeClassAndObject(output, concurrentSkipListMap.comparator());
		}

		@Override
		protected ConcurrentSkipListMap create (Kryo kryo, Input input, Class<? extends ConcurrentSkipListMap> type,
			int size) {
			return createMap(kryo, type, (Comparator)kryo.readClassAndObject(input));
		}

		@Override
		protected ConcurrentSkipListMap createCopy (Kryo kryo, ConcurrentSkipListMap original) {
			return createMap(kryo, original.getClass(), original.comparator());
		}

		private ConcurrentSkipListMap createMap (Kryo kryo, Class<? extends ConcurrentSkipListMap> type, Comparator comparator) {
			if (type == ConcurrentSkipListMap.class || type == null) return new ConcurrentSkipListMap(comparator);
			return newInstance(kryo, type, new Class[] {Comparator.class}, comparator); // Subclass.
		}
	}

	/** Serializer for {@link TreeSet} and any subclass.
	 * @author Tumi {@literal <serverperformance@gmail.com>} (enhacements) */
	public static class TreeSetSerializer extends CollectionSerializer<TreeSet> {
		protected void writeHeader (Kryo kryo, Output output, TreeSet treeSet) {
			kryo.writeClassAndObject(output, treeSet.comparator());
		}

		protected TreeSet create (Kryo kryo, Input input, Class<? extends TreeSet> type, int size) {
			return createTreeSet(kryo, type, (Comparator)kryo.readClassAndObject(input));
		}

		protected TreeSet createCopy (Kryo kryo, TreeSet original) {
			return createTreeSet(kryo, original.getClass(), original.comparator());
		}

		private TreeSet createTreeSet (Kryo kryo, Class<? extends TreeSet> type, Comparator comparator) {
			if (type == TreeSet.class || type == null) return new TreeSet(comparator);
			return newInstance(kryo, type, new Class[] {Comparator.class}, comparator); // Subclass.
		}
	}

	/** Serializer for {@link PriorityQueue} and any subclass.
	 * @author Nathan Sweet */
	public static class PriorityQueueSerializer extends CollectionSerializer<PriorityQueue> {
		protected void writeHeader (Kryo kryo, Output output, PriorityQueue queue) {
			kryo.writeClassAndObject(output, queue.comparator());
		}

		protected PriorityQueue create (Kryo kryo, Input input, Class<? extends PriorityQueue> type, int size) {
			return createPriorityQueue(kryo, type, size, (Comparator)kryo.readClassAndObject(input));
		}

		protected PriorityQueue createCopy (Kryo kryo, PriorityQueue original) {
			return createPriorityQueue(kryo, original.getClass(), original.size(), original.comparator());
		}

		private PriorityQueue createPriorityQueue (Kryo kryo, Class<? extends PriorityQueue> type, int size,
			Comparator comparator) {
			int initialCapacity = Math.max(size, 1);
			if (type == PriorityQueue.class || type == null) return new PriorityQueue(initialCapacity, comparator);
			return newInstance(kryo, type, new Class[] {int.class, Comparator.class}, initialCapacity, comparator); // Subclass.
		}
	}

	/** Serializer for {@link ConcurrentSkipListSet} and any subclass, which writes its comparator like
	 * {@link TreeSetSerializer}. */
	public static class ConcurrentSkipListSetSerializer extends CollectionSerializer<ConcurrentSkipListSet> {
		protected void writeHeader (Kryo kryo, Output output, ConcurrentSkipListSet set) {
			kryo.writeClassAndObject(output, set.comparator());
		}

		protected ConcurrentSkipListSet create (Kryo kryo, Input input, Class<? extends ConcurrentSkipListSet> type, int size) {
			return createSet(kryo, type, (Comparator)kryo.readClassAndObject(input));
		}

		protected ConcurrentSkipListSet createCopy (Kryo kryo, ConcurrentSkipListSet original) {
			return createSet(kryo, original.getClass(), original.comparator());
		}

		private ConcurrentSkipListSet createSet (Kryo kryo, Class<? extends ConcurrentSkipListSet> type, Comparator comparator) {
			if (type == ConcurrentSkipListSet.class || type == null) return new ConcurrentSkipListSet(comparator);
			return newInstance(kryo, type, new Class[] {Comparator.class}, comparator); // Subclass.
		}
	}

	/** Serializer for {@link PriorityBlockingQueue} and any subclass, which writes its comparator like
	 * {@link PriorityQueueSerializer}. */
	public static class PriorityBlockingQueueSerializer extends CollectionSerializer<PriorityBlockingQueue> {
		protected void writeHeader (Kryo kryo, Output output, PriorityBlockingQueue queue) {
			kryo.writeClassAndObject(output, queue.comparator());
		}

		protected PriorityBlockingQueue create (Kryo kryo, Input input, Class<? extends PriorityBlockingQueue> type, int size) {
			return createQueue(kryo, type, size, (Comparator)kryo.readClassAndObject(input));
		}

		protected PriorityBlockingQueue createCopy (Kryo kryo, PriorityBlockingQueue original) {
			return createQueue(kryo, original.getClass(), original.size(), original.comparator());
		}

		private PriorityBlockingQueue createQueue (Kryo kryo, Class<? extends PriorityBlockingQueue> type, int size,
			Comparator comparator) {
			int initialCapacity = Math.max(size, 1);
			if (type == PriorityBlockingQueue.class || type == null) return new PriorityBlockingQueue(initialCapacity, comparator);
			return newInstance(kryo, type, new Class[] {int.class, Comparator.class}, initialCapacity, comparator); // Subclass.
		}
	}

	/** Serializer for {@link ArrayBlockingQueue} and any subclass, which writes the capacity. The fairness is not written, because
	 * it can't be read with public API, so the queue is read as not fair. */
	public static class ArrayBlockingQueueSerializer extends CollectionSerializer<ArrayBlockingQueue> {
		protected void writeHeader (Kryo kryo, Output output, ArrayBlockingQueue queue) {
			output.writeVarInt(queue.size() + queue.remainingCapacity(), true);
		}

		protected ArrayBlockingQueue create (Kryo kryo, Input input, Class<? extends ArrayBlockingQueue> type, int size) {
			return createQueue(kryo, type, readCapacity(input, size, true));
		}

		protected ArrayBlockingQueue createCopy (Kryo kryo, ArrayBlockingQueue original) {
			return createQueue(kryo, original.getClass(), original.size() + original.remainingCapacity());
		}

		private ArrayBlockingQueue createQueue (Kryo kryo, Class<? extends ArrayBlockingQueue> type, int capacity) {
			if (type == ArrayBlockingQueue.class || type == null) return new ArrayBlockingQueue(capacity);
			return newInstance(kryo, type, new Class[] {int.class}, capacity); // Subclass.
		}
	}

	/** Serializer for {@link LinkedBlockingQueue} and any subclass, which writes the capacity. */
	public static class LinkedBlockingQueueSerializer extends CollectionSerializer<LinkedBlockingQueue> {
		protected void writeHeader (Kryo kryo, Output output, LinkedBlockingQueue queue) {
			output.writeVarInt(queue.size() + queue.remainingCapacity(), true); // Integer.MAX_VALUE if not bounded.
		}

		protected LinkedBlockingQueue create (Kryo kryo, Input input, Class<? extends LinkedBlockingQueue> type, int size) {
			return createQueue(kryo, type, readCapacity(input, size, false));
		}

		protected LinkedBlockingQueue createCopy (Kryo kryo, LinkedBlockingQueue original) {
			return createQueue(kryo, original.getClass(), original.size() + original.remainingCapacity());
		}

		private LinkedBlockingQueue createQueue (Kryo kryo, Class<? extends LinkedBlockingQueue> type, int capacity) {
			if (type == LinkedBlockingQueue.class || type == null) return new LinkedBlockingQueue(capacity);
			return newInstance(kryo, type, new Class[] {int.class}, capacity); // Subclass.
		}
	}

	/** Serializer for {@link LinkedBlockingDeque} and any subclass, which writes the capacity. */
	public static class LinkedBlockingDequeSerializer extends CollectionSerializer<LinkedBlockingDeque> {
		protected void writeHeader (Kryo kryo, Output output, LinkedBlockingDeque deque) {
			output.writeVarInt(deque.size() + deque.remainingCapacity(), true); // Integer.MAX_VALUE if not bounded.
		}

		protected LinkedBlockingDeque create (Kryo kryo, Input input, Class<? extends LinkedBlockingDeque> type, int size) {
			return createDeque(kryo, type, readCapacity(input, size, false));
		}

		protected LinkedBlockingDeque createCopy (Kryo kryo, LinkedBlockingDeque original) {
			return createDeque(kryo, original.getClass(), original.size() + original.remainingCapacity());
		}

		private LinkedBlockingDeque createDeque (Kryo kryo, Class<? extends LinkedBlockingDeque> type, int capacity) {
			if (type == LinkedBlockingDeque.class || type == null) return new LinkedBlockingDeque(capacity);
			return newInstance(kryo, type, new Class[] {int.class}, capacity); // Subclass.
		}
	}

	/** Serializer for {@link ByteBuffer}, which writes the bytes up to the limit, the position, limit and capacity, the byte order
	 * and whether it is direct or read-only. The mark can't be read with public API and is not written. A buffer that shares its
	 * content, eg a slice, is read with its own content. */
	@IgnoreAndroid // The Android API level 26 has no covariant ByteBuffer methods like position(int), but D8 replaces them.
	public static class ByteBufferSerializer extends Serializer<ByteBuffer> {
		private static final int DIRECT = 1, READ_ONLY = 2, LITTLE_ENDIAN = 4;

		public void write (Kryo kryo, Output output, ByteBuffer buffer) {
			output.writeByte((buffer.isDirect() ? DIRECT : 0) | (buffer.isReadOnly() ? READ_ONLY : 0)
				| (buffer.order() == ByteOrder.LITTLE_ENDIAN ? LITTLE_ENDIAN : 0));
			int limit = buffer.limit();
			output.writeVarInt(buffer.capacity(), true);
			output.writeVarInt(limit, true);
			output.writeVarInt(buffer.position(), true);
			if (buffer.hasArray())
				output.writeBytes(buffer.array(), buffer.arrayOffset(), limit);
			else {
				byte[] bytes = new byte[limit];
				buffer.duplicate().position(0).get(bytes);
				output.writeBytes(bytes);
			}
		}

		public ByteBuffer read (Kryo kryo, Input input, Class<? extends ByteBuffer> type) {
			int flags = input.readByte(), capacity = input.readVarInt(true), limit = input.readVarInt(true);
			int position = input.readVarInt(true);
			if (position < 0 || position > limit || limit > capacity || capacity > input.getMaxArraySize())
				throw new KryoException(
					"Invalid ByteBuffer, position: " + position + ", limit: " + limit + ", capacity: " + capacity);
			ByteBuffer buffer = (flags & DIRECT) != 0 ? ByteBuffer.allocateDirect(capacity) : ByteBuffer.allocate(capacity);
			if (buffer.hasArray())
				input.readBytes(buffer.array(), 0, limit);
			else
				buffer.put(input.readBytes(limit));
			buffer.limit(limit).position(position);
			if ((flags & READ_ONLY) != 0) buffer = buffer.asReadOnlyBuffer();
			return buffer.order((flags & LITTLE_ENDIAN) != 0 ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN);
		}

		public ByteBuffer copy (Kryo kryo, ByteBuffer original) {
			ByteBuffer copy = original.isDirect() ? ByteBuffer.allocateDirect(original.capacity())
				: ByteBuffer.allocate(original.capacity());
			copy.put(original.duplicate().clear()).limit(original.limit()).position(original.position());
			if (original.isReadOnly()) copy = copy.asReadOnlyBuffer();
			return copy.order(original.order());
		}
	}

	/** Reads the capacity of a bounded queue, which must hold its elements.
	 * @param allocates If true, the queue allocates an array for the capacity. The capacity isn't backed by bytes in the input, so
	 *           {@link Input#getMaxArraySize()} is the only limit for a corrupt or malicious capacity. */
	static int readCapacity (Input input, int size, boolean allocates) {
		int capacity = input.readVarInt(true);
		if (capacity < Math.max(size, 1)) throw new KryoException("Invalid capacity: " + capacity + ", size: " + size);
		if (allocates && capacity > input.getMaxArraySize())
			throw new KryoException("Capacity larger than maxArraySize: " + capacity + " > " + input.getMaxArraySize());
		return capacity;
	}

	/** Serializer for {@link Collections#reverseOrder()} and {@link Comparator#reverseOrder()}. It has no fields, so the data is
	 * the same as with FieldSerializer, which can't create it without a no-arg constructor. */
	public static class ReverseOrderSerializer extends ImmutableSerializer<Comparator> {
		public void write (Kryo kryo, Output output, Comparator comparator) {
		}

		public Comparator read (Kryo kryo, Input input, Class<? extends Comparator> type) {
			return Collections.reverseOrder();
		}
	}

	/** Serializer for {@link Collections#reverseOrder(Comparator)}. It writes the reversed comparator like FieldSerializer writes
	 * its field, which is private in java.util. */
	public static class ReverseOrderComparatorSerializer extends ImmutableSerializer<Comparator> {
		public void write (Kryo kryo, Output output, Comparator comparator) {
			kryo.writeClassAndObject(output, comparator.reversed());
		}

		public Comparator read (Kryo kryo, Input input, Class<? extends Comparator> type) {
			return Collections.reverseOrder((Comparator)kryo.readClassAndObject(input));
		}
	}

	/** Serializer for {@link String#CASE_INSENSITIVE_ORDER}. It has no fields, so the data is the same as with FieldSerializer,
	 * which can't create it without a no-arg constructor. */
	public static class CaseInsensitiveOrderSerializer extends ImmutableSerializer<Comparator> {
		public void write (Kryo kryo, Output output, Comparator comparator) {
		}

		public Comparator read (Kryo kryo, Input input, Class<? extends Comparator> type) {
			return String.CASE_INSENSITIVE_ORDER;
		}
	}

	/** Creates an instance of a subclass with the public constructor for the parameter types, or with
	 * {@link Kryo#newInstance(Class)} if it has none, eg a subclass that passes a fixed comparator or capacity to the super
	 * constructor. Like CollectionSerializer, this creates a broken object if the instantiator strategy doesn't call a
	 * constructor, eg StdInstantiatorStrategy for a class without a no-arg constructor. */
	static <T> T newInstance (Kryo kryo, Class<? extends T> type, Class[] parameterTypes, Object... arguments) {
		Constructor<? extends T> constructor;
		try {
			constructor = type.getConstructor(parameterTypes);
		} catch (NoSuchMethodException ex) {
			return kryo.newInstance(type);
		}
		try {
			try {
				constructor.setAccessible(true); // A public constructor of a class that isn't public.
			} catch (RuntimeException ignored) {
			}
			return constructor.newInstance(arguments);
		} catch (Exception ex) {
			throw new KryoException("Unable to create " + className(type) + " with a constructor for " + classNames(parameterTypes)
				+ ".", ex);
		}
	}

	/** Serializer for {@link File}, which writes its path. */
	public static class FileSerializer extends ImmutableSerializer<File> {
		public void write (Kryo kryo, Output output, File file) {
			output.writeString(file.getPath());
		}

		public File read (Kryo kryo, Input input, Class<? extends File> type) {
			return new File(input.readString());
		}
	}

	/** Serializer for {@link InetAddress}, {@link java.net.Inet4Address} and {@link Inet6Address}, which writes the host name, if
	 * known, and the IP address. Reading doesn't look up the host name or the address. */
	public static class InetAddressSerializer extends ImmutableSerializer<InetAddress> {
		public void write (Kryo kryo, Output output, InetAddress address) {
			write(output, address);
		}

		public InetAddress read (Kryo kryo, Input input, Class<? extends InetAddress> type) {
			return read(input);
		}

		static void write (Output output, InetAddress address) {
			// toString is "host name/IP address", with an empty host name if it is not known. getHostName would look it up.
			String string = address.toString();
			int slash = string.indexOf('/');
			output.writeString(slash > 0 ? string.substring(0, slash) : null);
			byte[] bytes = address.getAddress();
			output.writeByte(bytes.length);
			output.writeBytes(bytes);
			if (address instanceof Inet6Address inet6) {
				// -1 if no scope is set, getScopeId returns 0 then.
				output.writeVarInt(string.indexOf('%', slash) == -1 ? -1 : inet6.getScopeId(), false);
			}
		}

		static InetAddress read (Input input) {
			String host = input.readString();
			byte[] bytes = input.readBytes(input.readByte());
			try {
				// Inet6Address keeps the class for IPv4-mapped addresses, which InetAddress.getByAddress returns as Inet4Address.
				if (bytes.length == 16) return Inet6Address.getByAddress(host, bytes, input.readVarInt(false));
				return InetAddress.getByAddress(host, bytes);
			} catch (UnknownHostException ex) { // Invalid address length.
				throw new KryoException("Invalid IP address length: " + bytes.length, ex);
			}
		}
	}

	/** Serializer for {@link InetSocketAddress}, which writes the address or, if it is unresolved, the host name, and the port.
	 * Reading doesn't resolve an unresolved address. */
	public static class InetSocketAddressSerializer extends ImmutableSerializer<InetSocketAddress> {
		public void write (Kryo kryo, Output output, InetSocketAddress address) {
			output.writeVarInt(address.getPort(), true);
			boolean unresolved = address.isUnresolved();
			output.writeBoolean(unresolved);
			if (unresolved)
				output.writeString(address.getHostString());
			else
				InetAddressSerializer.write(output, address.getAddress());
		}

		public InetSocketAddress read (Kryo kryo, Input input, Class<? extends InetSocketAddress> type) {
			int port = input.readVarInt(true);
			if (input.readBoolean()) return InetSocketAddress.createUnresolved(input.readString(), port);
			return new InetSocketAddress(InetAddressSerializer.read(input), port);
		}
	}

	/** Serializer for {@link KeySetView}.
	 * @author Andreas Bergander */
	public static class KeySetViewSerializer extends Serializer<ConcurrentHashMap.KeySetView> {
		public void write (Kryo kryo, Output output, ConcurrentHashMap.KeySetView set) {
			kryo.writeClassAndObject(output, set.getMap());
			kryo.writeClassAndObject(output, set.getMappedValue());
		}

		public ConcurrentHashMap.KeySetView read (Kryo kryo, Input input, Class<? extends ConcurrentHashMap.KeySetView> type) {
			return createKeySetView((ConcurrentHashMap)kryo.readClassAndObject(input), kryo.readClassAndObject(input));
		}

		public ConcurrentHashMap.KeySetView copy (Kryo kryo, ConcurrentHashMap.KeySetView original) {
			return createKeySetView(kryo.copy(original.getMap()), kryo.copy(original.getMappedValue()));
		}

		private ConcurrentHashMap.KeySetView createKeySetView (ConcurrentHashMap map, Object mappedValue) {
			// Map#keySet(), because ConcurrentHashMap#keySet() returns a Set on Android.
			return mappedValue == null ? (ConcurrentHashMap.KeySetView)((Map)map).keySet() : map.keySet(mappedValue);
		}
	}

	/** Serializer for {@link Locale} (immutables).
	 * @author Tumi {@literal <serverperformance@gmail.com>} */
	public static class LocaleSerializer extends ImmutableSerializer<Locale> {
		// Missing constants in j.u.Locale for common locale
		public static final Locale SPANISH = new Locale("es", "", "");
		public static final Locale SPAIN = new Locale("es", "ES", "");

		protected Locale create (String language, String country, String variant) {
			// Fast-path for default locale in this system (may not be in the Locale constants list). Not if it has a script or
			// extensions, which language, country and variant don't include.
			Locale defaultLocale = Locale.getDefault();
			if (isSameLocale(defaultLocale, language, country, variant) && defaultLocale.getScript().isEmpty()
				&& !defaultLocale.hasExtensions()) return defaultLocale;
			// Fast-paths for constants declared in java.util.Locale :
			// 1. "US" locale (typical forced default in many applications)
			if (defaultLocale != Locale.US && isSameLocale(Locale.US, language, country, variant)) return Locale.US;
			// 2. Language-only constant locales
			if (isSameLocale(Locale.ENGLISH, language, country, variant)) return Locale.ENGLISH;
			if (isSameLocale(Locale.GERMAN, language, country, variant)) return Locale.GERMAN;
			if (isSameLocale(SPANISH, language, country, variant)) return SPANISH;
			if (isSameLocale(Locale.FRENCH, language, country, variant)) return Locale.FRENCH;
			if (isSameLocale(Locale.ITALIAN, language, country, variant)) return Locale.ITALIAN;
			if (isSameLocale(Locale.JAPANESE, language, country, variant)) return Locale.JAPANESE;
			if (isSameLocale(Locale.KOREAN, language, country, variant)) return Locale.KOREAN;
			if (isSameLocale(Locale.SIMPLIFIED_CHINESE, language, country, variant)) return Locale.SIMPLIFIED_CHINESE;
			if (isSameLocale(Locale.CHINESE, language, country, variant)) return Locale.CHINESE;
			if (isSameLocale(Locale.TRADITIONAL_CHINESE, language, country, variant)) return Locale.TRADITIONAL_CHINESE;
			// 2. Language with Country constant locales
			if (isSameLocale(Locale.UK, language, country, variant)) return Locale.UK;
			if (isSameLocale(Locale.GERMANY, language, country, variant)) return Locale.GERMANY;
			if (isSameLocale(SPAIN, language, country, variant)) return SPAIN;
			if (isSameLocale(Locale.FRANCE, language, country, variant)) return Locale.FRANCE;
			if (isSameLocale(Locale.ITALY, language, country, variant)) return Locale.ITALY;
			if (isSameLocale(Locale.JAPAN, language, country, variant)) return Locale.JAPAN;
			if (isSameLocale(Locale.KOREA, language, country, variant)) return Locale.KOREA;
			// if (isSameLocale(Locale.CHINA, language, country, variant)) // CHINA==SIMPLIFIED_CHINESE, see Locale.java
			// return Locale.CHINA;
			// if (isSameLocale(Locale.PRC, language, country, variant)) // PRC==SIMPLIFIED_CHINESE, see Locale.java
			// return Locale.PRC;
			// if (isSameLocale(Locale.TAIWAN, language, country, variant)) // TAIWAN==SIMPLIFIED_CHINESE, see Locale.java
			// return Locale.TAIWAN;
			if (isSameLocale(Locale.CANADA, language, country, variant)) return Locale.CANADA;
			if (isSameLocale(Locale.CANADA_FRENCH, language, country, variant)) return Locale.CANADA_FRENCH;

			return new Locale(language, country, variant);
		}

		public void write (Kryo kryo, Output output, Locale l) {
			if (needsLanguageTag(l) && kryo.getFormat() != Format.KRYO5) {
				// A null language, which Kryo 5 never wrote, marks a language tag. It also contains the script and extensions.
				output.writeAscii(null);
				output.writeAscii(l.toLanguageTag());
				return;
			}
			output.writeAscii(l.getLanguage());
			output.writeAscii(l.getCountry());
			output.writeString(l.getVariant());
		}

		public Locale read (Kryo kryo, Input input, Class<? extends Locale> type) {
			String language = input.readString();
			if (language == null) return Locale.forLanguageTag(input.readString());
			String country = input.readString();
			String variant = input.readString();
			return create(language, country, variant);
		}

		/** Returns true if the language, country and variant don't make the locale, because it has a script or extensions.
		 * {@code ja_JP_JP} and {@code th_TH_TH} get their extensions from the variant. */
		private static boolean needsLanguageTag (Locale l) {
			if (!l.getScript().isEmpty()) return true;
			return l.hasExtensions() && !l.equals(new Locale(l.getLanguage(), l.getCountry(), l.getVariant()));
		}

		protected static boolean isSameLocale (Locale locale, String language, String country, String variant) {
			return (locale.getLanguage().equals(language) && locale.getCountry().equals(country)
				&& locale.getVariant().equals(variant));
		}
	}

	/** Serializer for {@link Charset}. */
	public static class CharsetSerializer extends ImmutableSerializer<Charset> {
		public void write (Kryo kryo, Output output, Charset object) {
			output.writeString(object.name());
		}

		public Charset read (Kryo kryo, Input input, Class<? extends Charset> type) {
			return Charset.forName(input.readString());
		}
	}

	/** Serializer for {@link URL}. */
	public static class URLSerializer extends ImmutableSerializer<URL> {
		public void write (Kryo kryo, Output output, URL object) {
			output.writeString(object.toExternalForm());
		}

		public URL read (Kryo kryo, Input input, Class<? extends URL> type) {
			try {
				return new java.net.URL(input.readString());
			} catch (MalformedURLException ex) {
				throw new KryoException(ex);
			}
		}
	}

	/** Serializer for {@link Arrays#asList(Object...)}. */
	public static class ArraysAsListSerializer extends CollectionSerializer<List> {
		protected List create (Kryo kryo, Input input, Class type, int size) {
			return new ArrayList(size);
		}

		public List read (Kryo kryo, Input input, Class type) {
			List list = super.read(kryo, input, type);
			if (list == null) return null;
			return Arrays.asList(list.toArray());
		}

		public List copy (Kryo kryo, List original) {
			Object[] copyArr = new Object[original.size()];
			List<Object> copy = Arrays.asList(copyArr);
			kryo.reference(copy);
			for (int i = 0; i < original.size(); i++) {
				copyArr[i] = kryo.copy(original.get(i));
			}
			return copy;
		}
	}

	/** Serializer for {@link BitSet} */
	public static class BitSetSerializer extends Serializer<BitSet> {
		public void write (Kryo kryo, Output output, BitSet set) {
			long[] values = set.toLongArray();
			output.writeVarInt(values.length, true);
			output.writeLongs(values, 0, values.length);
		}

		public BitSet read (Kryo kryo, Input input, Class type) {
			int length = input.readVarInt(true);
			long[] values = input.readLongs(length);
			return BitSet.valueOf(values);
		}

		public BitSet copy (Kryo kryo, BitSet original) {
			return BitSet.valueOf(original.toLongArray());
		}
	}

	/** Serializer for {@link Pattern} */
	public static class PatternSerializer extends ImmutableSerializer<Pattern> {
		public void write (final Kryo kryo, final Output output, final Pattern pattern) {
			output.writeString(pattern.pattern());
			output.writeInt(pattern.flags(), true);
		}

		public Pattern read (final Kryo kryo, final Input input, final Class<? extends Pattern> patternClass) {
			String regex = input.readString();
			int flags = input.readInt(true);
			return Pattern.compile(regex, flags);
		}
	}

	/** Serializer for {@link URI} */
	public static class URISerializer extends ImmutableSerializer<java.net.URI> {
		public void write (Kryo kryo, Output output, URI uri) {
			output.writeString(uri.toString());
		}

		public URI read (Kryo kryo, Input input, Class<? extends URI> uriClass) {
			try {
				return new URI(input.readString());
			} catch (URISyntaxException ex) {
				throw new KryoException(ex);
			}
		}
	}

	/** Serializer for {@link UUID} */
	public static class UUIDSerializer extends ImmutableSerializer<UUID> {
		public void write (Kryo kryo, Output output, UUID uuid) {
			output.writeLong(uuid.getMostSignificantBits());
			output.writeLong(uuid.getLeastSignificantBits());
		}

		public UUID read (final Kryo kryo, final Input input, final Class<? extends UUID> uuidClass) {
			return new UUID(input.readLong(), input.readLong());
		}
	}

	/** Serializer for {@link AtomicBoolean} */
	public static class AtomicBooleanSerializer extends Serializer<AtomicBoolean> {
		public void write (Kryo kryo, Output output, AtomicBoolean object) {
			output.writeBoolean(object.get());
		}

		public AtomicBoolean read (Kryo kryo, Input input, Class<? extends AtomicBoolean> type) {
			AtomicBoolean object = create(kryo, type);
			object.set(input.readBoolean());
			return object;
		}

		public AtomicBoolean copy (Kryo kryo, AtomicBoolean original) {
			AtomicBoolean copy = create(kryo, original.getClass());
			copy.set(original.get());
			return copy;
		}

		private AtomicBoolean create (Kryo kryo, Class<? extends AtomicBoolean> type) {
			if (type == AtomicBoolean.class || type == null) return new AtomicBoolean();
			return kryo.newInstance(type);
		}
	}

	/** Serializer for {@link AtomicInteger} */
	public static class AtomicIntegerSerializer extends Serializer<AtomicInteger> {
		public void write (Kryo kryo, Output output, AtomicInteger object) {
			output.writeInt(object.get());
		}

		public AtomicInteger read (Kryo kryo, Input input, Class<? extends AtomicInteger> type) {
			AtomicInteger object = create(kryo, type);
			object.set(input.readInt());
			return object;
		}

		public AtomicInteger copy (Kryo kryo, AtomicInteger original) {
			AtomicInteger copy = create(kryo, original.getClass());
			copy.set(original.get());
			return copy;
		}

		private AtomicInteger create (Kryo kryo, Class<? extends AtomicInteger> type) {
			if (type == AtomicInteger.class || type == null) return new AtomicInteger();
			return kryo.newInstance(type);
		}
	}

	/** Serializer for {@link AtomicLong} */
	public static class AtomicLongSerializer extends Serializer<AtomicLong> {
		public void write (Kryo kryo, Output output, AtomicLong object) {
			output.writeLong(object.get());
		}

		public AtomicLong read (Kryo kryo, Input input, Class<? extends AtomicLong> type) {
			AtomicLong object = create(kryo, type);
			object.set(input.readLong());
			return object;
		}

		public AtomicLong copy (Kryo kryo, AtomicLong original) {
			AtomicLong copy = create(kryo, original.getClass());
			copy.set(original.get());
			return copy;
		}

		private AtomicLong create (Kryo kryo, Class<? extends AtomicLong> type) {
			if (type == AtomicLong.class || type == null) return new AtomicLong();
			return kryo.newInstance(type);
		}
	}

	/** Serializer for {@link AtomicReference} */
	public static class AtomicReferenceSerializer extends Serializer<AtomicReference> {
		public void write (Kryo kryo, Output output, AtomicReference object) {
			kryo.writeClassAndObject(output, object.get());
		}

		public AtomicReference read (Kryo kryo, Input input, Class<? extends AtomicReference> type) {
			AtomicReference object = create(kryo, type);
			kryo.reference(object);
			object.set(kryo.readClassAndObject(input));
			return object;
		}

		public AtomicReference copy (Kryo kryo, AtomicReference original) {
			AtomicReference copy = create(kryo, original.getClass());
			kryo.reference(copy);
			copy.set(kryo.copy(original.get()));
			return copy;
		}

		private AtomicReference create (Kryo kryo, Class<? extends AtomicReference> type) {
			if (type == AtomicReference.class || type == null) return new AtomicReference();
			return kryo.newInstance(type);
		}
	}

	/** Serializer for the map entries of the JDK: {@code Map.entry}, {@link AbstractMap.SimpleEntry} and
	 * {@link AbstractMap.SimpleImmutableEntry}. Writes the key and the value like FieldSerializer does, which can't access their
	 * fields on Java 16+ without {@code --add-opens java.base/java.util=ALL-UNNAMED}: with their classes, or without them if the
	 * type arguments of the entry are known and final, eg from a field {@code Map.Entry<String, Integer>}. With references, the
	 * value of a mutable entry can reference the entry, but its key can't, because the entry is created with the key. The key and
	 * the value of an immutable entry can't, because the entry is created after they are read. */
	public static class MapEntrySerializer extends Serializer<Entry> {
		private static final Class[] noTypes = new Class[2];
		private final BiFunction<Object, Object, Entry> factory;
		private final boolean mutable;

		/** @param factory Creates an entry from a key and a value.
		 * @param mutable If true, the entry is created with a null value and the value is set with {@link Entry#setValue(Object)}
		 *           after the entry is registered as a reference, so the value can reference the entry. */
		public MapEntrySerializer (BiFunction<Object, Object, Entry> factory, boolean mutable) {
			this.factory = factory;
			this.mutable = mutable;
		}

		public void write (Kryo kryo, Output output, Entry object) {
			Class[] types = types(kryo);
			writeObject(kryo, output, object.getKey(), types[0]);
			writeObject(kryo, output, object.getValue(), types[1]);
		}

		/** Returns the classes of the key and the value if the type arguments of the entry are known and final, otherwise null.
		 * Like FieldSerializer, which doesn't resolve the type arguments of a type variable field, the type arguments of the key
		 * and the value, eg {@code List<String>}, are not used for their elements, so the data is the same as FieldSerializer
		 * wrote. */
		private Class[] types (Kryo kryo) {
			Generics generics = kryo.getGenerics();
			GenericType[] genericTypes = generics.nextGenericTypes(Entry.class);
			if (genericTypes == null) return noTypes;
			generics.popGenericType(); // Pushed by nextGenericTypes for the value.
			Class keyType = genericTypes[0].resolve(generics), valueType = genericTypes[1].resolve(generics);
			return new Class[] {keyType != null && kryo.isFinal(keyType) ? keyType : null,
				valueType != null && kryo.isFinal(valueType) ? valueType : null};
		}

		private void writeObject (Kryo kryo, Output output, Object value, @Null Class type) {
			if (type == null)
				kryo.writeClassAndObject(output, value);
			else
				kryo.writeObjectOrNull(output, value, kryo.getSerializer(type));
		}

		public Entry read (Kryo kryo, Input input, Class<? extends Entry> type) {
			Class[] types = types(kryo);
			Object key = readObject(kryo, input, types[0]);
			if (!mutable) return factory.apply(key, readObject(kryo, input, types[1]));
			Entry entry = factory.apply(key, null);
			kryo.reference(entry);
			entry.setValue(readObject(kryo, input, types[1]));
			return entry;
		}

		private Object readObject (Kryo kryo, Input input, @Null Class type) {
			if (type == null) return kryo.readClassAndObject(input);
			return kryo.readObjectOrNull(input, type, kryo.getSerializer(type));
		}

		public Entry copy (Kryo kryo, Entry original) {
			Object key = kryo.copy(original.getKey());
			if (!mutable) return factory.apply(key, kryo.copy(original.getValue()));
			Entry entry = factory.apply(key, null);
			kryo.reference(entry);
			entry.setValue(kryo.copy(original.getValue()));
			return entry;
		}
	}
}
