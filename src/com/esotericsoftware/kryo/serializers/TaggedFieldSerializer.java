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
import static com.esotericsoftware.kryo.util.Log.*;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.Kryo.Format;
import com.esotericsoftware.kryo.KryoException;
import com.esotericsoftware.kryo.Registration;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;
import com.esotericsoftware.kryo.util.IntMap;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import java.util.ArrayList;

/** Serializes objects using direct field assignment for fields that have a <code>@Tag(int)</code> annotation, providing backward
 * compatibility and optional forward compatibility. This means fields can be added or renamed and optionally removed without
 * invalidating previously serialized bytes. Changing the type of a field is not supported.
 * <p>
 * Fields are identified by the {@link Tag} annotation. Fields can be renamed without affecting serialization. Field tag values
 * must be unique, both within a class and all its super classes. An exception is thrown if duplicate tag values are encountered.
 * <p>
 * The forward and backward compatibility and serialization performance depend on
 * {@link TaggedFieldSerializerConfig#setReadUnknownTagData(boolean)} and
 * {@link TaggedFieldSerializerConfig#setChunkedEncoding(boolean)}. Additionally, a varint is written before each field for the
 * tag value.
 * <p>
 * If <code>readUnknownTagData</code> and <code>chunkedEncoding</code> are false, fields must not be removed but the
 * {@link Deprecated} annotation can be applied. Deprecated fields are read when reading old bytes but aren't written to new
 * bytes. Classes can evolve by reading the values of deprecated fields and writing them elsewhere. Fields can be renamed and/or
 * made private to reduce clutter in the class (eg, <code>ignored1</code>, <code>ignored2</code>).
 * <p>
 * Compared to {@link VersionFieldSerializer}, TaggedFieldSerializer allows renaming and deprecating fields, so has more
 * flexibility for classes to evolve. This comes at the cost of one varint per field.
 * @author Nathan Sweet */
public class TaggedFieldSerializer<T> extends FieldSerializer<T> {
	/** The fields that are written, which are not deprecated, and the fields by tag. */
	private CachedField[] writeTags;
	private IntMap<CachedField> readTags;
	private final TaggedFieldSerializerConfig config;

	public TaggedFieldSerializer (Kryo kryo, Class type) {
		this(kryo, type, new TaggedFieldSerializerConfig());
	}

	public TaggedFieldSerializer (Kryo kryo, Class type, TaggedFieldSerializerConfig config) {
		super(kryo, type, config);
		this.config = config;
		setAcceptsNull(true);
	}

	protected void initializeCachedFields () {
		// Remove untagged fields.
		cachedFields.removeFields(cachedField -> {
			if (cachedField.field.getAnnotation(Tag.class) != null) return false;
			if (TRACE) trace("kryo", "Ignoring field without tag: " + cachedField);
			return true;
		});
	}

	void cachedFieldsChanged (CachedField[] fields) {
		// Cache tag values.
		ArrayList writeTags = new ArrayList(fields.length);
		readTags = new IntMap((int)(fields.length / 0.8f));
		for (CachedField cachedField : fields) {
			Field field = cachedField.field;
			int tag = field.getAnnotation(Tag.class).value();
			if (readTags.containsKey(tag))
				throw new KryoException(String.format("Duplicate tag %d on fields: %s and %s", tag, field, readTags.get(tag).field));
			readTags.put(tag, cachedField);
			if (field.getAnnotation(Deprecated.class) == null) writeTags.add(cachedField);
			cachedField.tag = tag;
		}
		this.writeTags = (CachedField[])writeTags.toArray(new CachedField[writeTags.size()]);
	}

	/** The chunked encoding of Kryo 5 writes the tags outside the chunks, so it doesn't use generated code. */
	boolean usesGeneratedCode () {
		return !(config.chunked && kryo.getFormat() == Format.KRYO5);
	}

	boolean writesClasses () {
		return config.readUnknownTagData;
	}

	/** Generates the code for the tagged fields, with their tags. */
	GeneratedFields generateCode () {
		CachedField[] writeTags = this.writeTags;
		int[] tags = new int[writeTags.length];
		for (int i = 0; i < tags.length; i++)
			tags[i] = writeTags[i].tag;
		return GeneratedFields.generate(this, writeTags, writesClasses(), tags);
	}

	/** Field values must be readable without the field, so they don't depend on the field's generic type when
	 * {@link TaggedFieldSerializerConfig#setReadUnknownTagData(boolean) readUnknownTagData} is true, except with
	 * {@link Format#KRYO5}, which used it. */
	protected boolean optimizeGenerics () {
		return kryo.getFormat() == Format.KRYO5 || !config.readUnknownTagData;
	}

	public void write (Kryo kryo, Output output, T object) {
		if (object == null) {
			output.writeByte(NULL);
			return;
		}

		CachedField[] writeTags = this.writeTags;
		output.writeVarInt(writeTags.length + 1, true);
		boolean readUnknownTagData = config.readUnknownTagData;
		ChunkedEncoding chunks = ChunkedEncoding.get(kryo, config.chunked, config.chunkSize);
		boolean chunked = chunks != null;
		Output fieldOutput = chunked ? chunks.beginWrite(output) : output;
		// The chunked encoding of Kryo 5 writes the tags and the header outside the chunks.
		Output objectOutput = chunks instanceof LegacyChunkedEncoding ? output : fieldOutput;
		int pop = pushTypeVariables();
		writeHeader(kryo, objectOutput, object);

		if (generated() != null) {
			writeGenerated(fieldOutput, object, chunks);
			popTypeVariables(pop);
			if (chunked) chunks.endWrite();
			return;
		}

		for (int i = 0, n = writeTags.length; i < n; i++) {
			CachedField cachedField = writeTags[i];
			if (TRACE) log("Write", cachedField, objectOutput.position());
			objectOutput.writeVarInt(cachedField.tag, true);
			long mark = chunked ? chunks.beginField(fieldOutput) : 0;

			try {
				// Write the value class so the field data can be read even if the field is removed.
				if (readUnknownTagData)
					cachedField.writeWithClass(kryo, fieldOutput, object);
				else
					cachedField.write(fieldOutput, object);
			} catch (Exception ex) {
				throw writeError(ex, cachedField, fieldOutput);
			}
			if (chunked) chunks.endField(fieldOutput, mark);
		}

		popTypeVariables(pop);
		if (chunked) chunks.endWrite();
	}

	/** Can be overidden to write data needed for {@link #create(Kryo, Input, Class)}. The default implementation does nothing. */
	protected void writeHeader (Kryo kryo, Output output, T object) {
	}

	public T read (Kryo kryo, Input input, Class<? extends T> type) {
		int fieldCount = input.readVarInt(true);
		if (fieldCount == NULL) return null;
		fieldCount--;

		ChunkedEncoding chunks = ChunkedEncoding.get(kryo, config.chunked, config.chunkSize);
		boolean chunked = chunks != null;
		int pop = pushTypeVariables();
		T object = null;
		try {
			// In the try block, so the read is ended if the data first written in the object can't be read.
			Input fieldInput = chunked ? chunks.beginRead(input) : input;
			Object[] values = null;
			if (recordConstructor == null) {
				object = create(kryo, input, type);
				kryo.reference(object);
			} else
				values = newRecordValues();

			// The generated code reads the tags this serializer writes, in its order, and falls back to readTag for other tags.
			if (values == null && fieldCount == writeTags.length && generated() != null) {
				readGenerated(fieldInput, object, chunks);
				return object;
			}

			boolean readUnknownTagData = config.readUnknownTagData;
			for (int i = 0; i < fieldCount; i++) {
				int tag = input.readVarInt(true); // With legacy chunks, the tags are outside the chunks.
				long end = chunked ? chunks.beginField(fieldInput) : 0;
				CachedField cachedField = readUnknownTagData ? null : readTags.get(tag);
				if (cachedField == null)
					readTag(fieldInput, tag, object, values, chunked);
				else {
					// Not in readTag, which would need a stack frame for each nested object.
					if (TRACE) log("Read", cachedField, fieldInput.position());
					try {
						if (values == null && !cachedField.isFinal)
							cachedField.read(fieldInput, object);
						else
							setValue(cachedField, object, values, cachedField.read(fieldInput));
					} catch (Exception ex) {
						throw readError(ex, cachedField, fieldInput);
					}
				}
				if (chunked) chunks.endField(fieldInput, end);
			}

			if (values != null) object = createRecord(values);
		} finally {
			// Also after an exception, which is caught if reading an unknown field fails.
			popTypeVariables(pop);
			if (chunked) chunks.endRead();
		}
		return object;
	}

	/** Reads the field for a tag, like {@link #read(Kryo, Input, Class)} does for one entry, inside the chunk if chunked. Called
	 * by the generated code when the tag is not the expected one.
	 * @param chunked If true, the data is skipped instead of throwing an exception, by the caller's endField. */
	void readTag (Input input, int tag, Object object, boolean chunked) {
		readTag(input, tag, object, null, chunked);
	}

	/** @param values The record values, or null to set the fields of the object. */
	private void readTag (Input input, int tag, Object object, Object[] values, boolean chunked) {
		CachedField cachedField = readTags.get(tag);
		Class valueClass = null;
		if (config.readUnknownTagData) {
			Registration registration = GeneratedFields.readClass(this, input, cachedField,
				cachedField == null ? "tag " + tag : cachedField.name, chunked);
			if (registration == GeneratedFields.skip) return;
			if (registration == null) {
				// The value is null, overwrite the value set by the constructor. Record values are already null.
				if (cachedField != null && values == null) setNull(cachedField, object);
				return;
			}
			valueClass = registration.getType();
			if (cachedField == null) {
				// Read unknown tag data in case it is a reference.
				if (TRACE) trace("kryo", "Read unknown tag " + tag + " data, type: " + className(valueClass));
				try {
					kryo.readObject(input, valueClass);
				} catch (KryoException ex) {
					String message = "Unable to read unknown tag " + tag + " data, type: " + className(valueClass) + " ("
						+ getType().getName() + ")";
					if (!chunked) throw new KryoException(message, ex);
					if (DEBUG) debug("kryo", message, ex);
				}
				return;
			}
		} else if (cachedField == null) {
			if (!chunked) throw new KryoException("Unknown field tag: " + tag + " (" + getType().getName() + ")");
			if (TRACE) trace("kryo", "Skip unknown field tag: " + tag);
			return;
		}

		if (TRACE) log("Read", cachedField, input.position());
		try {
			if (values == null && !cachedField.isFinal)
				cachedField.readWithClass(input, object, valueClass);
			else
				setValue(cachedField, object, values, cachedField.readWithClass(input, valueClass));
		} catch (Exception ex) {
			throw readError(ex, cachedField, input);
		}
	}

	public TaggedFieldSerializerConfig getTaggedFieldSerializerConfig () {
		return config;
	}

	/** Marks a field for serialization. */
	@Retention(RetentionPolicy.RUNTIME)
	@Target(ElementType.FIELD)
	public @interface Tag {
		int value();
	}

	/** Configuration for TaggedFieldSerializer instances. */
	public static class TaggedFieldSerializerConfig extends FieldSerializerConfig {
		boolean readUnknownTagData, chunked;
		int chunkSize = 1024;

		public TaggedFieldSerializerConfig clone () {
			return (TaggedFieldSerializerConfig)super.clone(); // Clone is ok as we have only primitive fields.
		}

		/** When false and encountering an unknown tag, an exception is thrown or, if {@link #setChunkedEncoding(boolean) chunked
		 * encoding} is enabled, the data is skipped.
		 * <p>
		 * When true, the type of each field value is written before the value. When an unknown tag is encountered, an attempt to
		 * read the data is made. This is used to skip the data and, if {@link Kryo#setReferences(boolean) references} are enabled,
		 * then any other values in the object graph referencing that data can still be deserialized. If reading the data fails (eg
		 * the class is unknown or has been removed) then an exception is thrown or, if {@link #setChunkedEncoding(boolean) chunked
		 * encoding} is enabled, the data is skipped.
		 * <p>
		 * If the data is skipped and {@link Kryo#setReferences(boolean) references} are enabled, references to objects in the
		 * skipped data are read as null. With the chunked encoding of Kryo 5 ({@link Format#KRYO5}), or a custom ReferenceResolver
		 * without {@link com.esotericsoftware.kryo.ReferenceResolver#getObjectCount() getObjectCount}, references in skipped data
		 * are not read and further deserialization receives the wrong references and fails.
		 * <p>
		 * Default is false. */
		public void setReadUnknownTagData (boolean readUnknownTagData) {
			this.readUnknownTagData = readUnknownTagData;
		}

		public boolean getReadUnknownTagData () {
			return readUnknownTagData;
		}

		/** When true, fields are written with chunked encoding to allow unknown field data to be skipped, eg when the class of a
		 * removed field no longer exists. Each field is written with its length. The outermost object with chunked encoding is
		 * buffered until it is written completely, it is not streamed. This impacts performance. With {@link Format#KRYO5}, the
		 * chunked encoding of Kryo 5 is used, which splits each field into chunks. Default is false.
		 * @see #setReadUnknownTagData(boolean) */
		public void setChunkedEncoding (boolean chunked) {
			this.chunked = chunked;
			if (TRACE) trace("kryo", "TaggedFieldSerializerConfig setChunked: " + chunked);
		}

		public boolean getChunkedEncoding () {
			return chunked;
		}

		/** The maximum size of each chunk for chunked encoding. It is only used with the Kryo 5 format ({@link Format#KRYO5}),
		 * which writes chunks like Kryo 5. The Kryo 6 format has no chunk size. Default is 1024.
		 * @deprecated The Kryo 6 format has no chunk size. */
		@Deprecated
		public void setChunkSize (int chunkSize) {
			this.chunkSize = chunkSize;
			if (TRACE) trace("kryo", "TaggedFieldSerializerConfig setChunkSize: " + chunkSize);
		}

		/** @deprecated The Kryo 6 format has no chunk size. */
		@Deprecated
		public int getChunkSize () {
			return chunkSize;
		}
	}
}
