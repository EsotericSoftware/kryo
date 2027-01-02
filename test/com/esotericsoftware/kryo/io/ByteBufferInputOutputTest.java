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

package com.esotericsoftware.kryo.io;

import static org.junit.jupiter.api.Assertions.*;

import com.esotericsoftware.kryo.KryoException;
import com.esotericsoftware.kryo.KryoTestCase;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.time.Duration;

import org.junit.jupiter.api.Test;

@SuppressWarnings("all")
class ByteBufferInputOutputTest extends KryoTestCase {
	@Test
	void testReadOnlyBufferUnderflow () {
		// Reading past the end of a read-only buffer throws buffer underflow, not ReadOnlyBufferException from compacting it.
		for (ByteBuffer buffer : new ByteBuffer[] {ByteBuffer.allocate(8), ByteBuffer.allocateDirect(8)}) {
			ByteBufferInput input = new ByteBufferInput(buffer.asReadOnlyBuffer());
			input.readLong();
			assertThrows(KryoBufferUnderflowException.class, input::readInt);
			input = new ByteBufferInput(buffer.asReadOnlyBuffer());
			input.readInt();
			assertThrows(KryoBufferUnderflowException.class, input::readLong); // Some bytes remaining.
		}

		// A read-only buffer can't be filled from a stream.
		ByteBufferInput input = new ByteBufferInput(ByteBuffer.allocate(8).asReadOnlyBuffer());
		input.setInputStream(new ByteArrayInputStream(new byte[8]));
		KryoException ex = assertThrows(KryoException.class, input::readInt);
		assertTrue(ex.getMessage().contains("read-only"), ex.getMessage());
	}

	@Test
	void testReadOnlyBufferOptionalReads () {
		// The InputStream methods read the bytes of a read-only buffer and then report its end.
		assertReadOnlyOptionalReads(new ByteBufferInput(ByteBuffer.allocate(3).asReadOnlyBuffer()));
		assertReadOnlyOptionalReads(new ByteBufferInput(ByteBuffer.allocateDirect(3).asReadOnlyBuffer()));

		// They can't fill it from a stream.
		ByteBufferInput input = new ByteBufferInput(ByteBuffer.allocate(8).asReadOnlyBuffer());
		input.setInputStream(new ByteArrayInputStream(new byte[8]));
		KryoException ex = assertThrows(KryoException.class, input::read);
		assertTrue(ex.getMessage().contains("read-only"), ex.getMessage());
	}

	/** Reads the 3 bytes of a read-only buffer with the InputStream methods, then checks that they report its end. */
	static void assertReadOnlyOptionalReads (ByteBufferInput input) {
		byte[] bytes = new byte[4];
		assertEquals(2, input.read(bytes, 0, 2));
		assertEquals(1, input.read(bytes, 0, 4));
		assertEquals(-1, input.read());
		assertEquals(-1, input.read(bytes, 0, 4));
		assertTrue(input.end());
	}

	@Test
	void testByteArrayOffsetAndCount () {
		// Only the count bytes at the offset are read, like Input(byte[], int, int).
		byte[] bytes = {1, 2, 3, 4, 5, 6, 7, 8};
		assertByteArrayOffsetAndCount(new ByteBufferInput(bytes, 2, 4));
		assertThrows(IndexOutOfBoundsException.class, () -> new ByteBufferInput(bytes, 6, 4));
	}

	/** Checks that an input constructed from {1, 2, 3, 4, 5, 6, 7, 8} with offset 2 and count 4 holds only those 4 bytes. */
	static void assertByteArrayOffsetAndCount (ByteBufferInput input) {
		assertEquals(0, input.position());
		assertEquals(4, input.limit());
		assertArrayEquals(new byte[] {3, 4, 5, 6}, input.readBytes(4));
		assertThrows(KryoBufferUnderflowException.class, input::readByte);
	}

	@Test
	void testByteBufferInputEnd () {
		ByteBufferInput in = new ByteBufferInput(new ByteArrayInputStream(new byte[] {123, 0, 0, 0}));
		assertFalse(in.end());
		in.setPosition(4);
		assertTrue(in.end());
	}

	@Test
	void testByteBufferInputPosition () {
		ByteBuffer byteBuffer = ByteBuffer.allocateDirect(4096);
		ByteBufferInput inputBuffer = new ByteBufferInput(byteBuffer);
		assertEquals(0, inputBuffer.position());
		assertEquals(0, inputBuffer.getByteBuffer().position());
		inputBuffer.setPosition(5);
		assertEquals(5, inputBuffer.position());
		assertEquals(5, inputBuffer.getByteBuffer().position());
	}

	@Test
	void testByteBufferInputLimit () {
		ByteBuffer byteBuffer = ByteBuffer.allocateDirect(4096);
		ByteBufferInput inputBuffer = new ByteBufferInput(byteBuffer);
		assertEquals(4096, inputBuffer.limit());
		assertEquals(4096, inputBuffer.getByteBuffer().limit());
		inputBuffer.setLimit(1000);
		assertEquals(1000, inputBuffer.limit());
		assertEquals(1000, inputBuffer.getByteBuffer().limit());
	}

	@Test
	void testByteBufferInputSkip () {
		ByteBuffer buffer = ByteBuffer.allocateDirect(4096);
		ByteBufferInput inputBuffer = new ByteBufferInput(buffer);
		assertEquals(0, inputBuffer.getByteBuffer().position());
		inputBuffer.skip(5);
		assertEquals(5, inputBuffer.getByteBuffer().position());
	}

	@Test
	void testByteBufferOutputPosition () {
		ByteBufferOutput outputBuffer = new ByteBufferOutput(4096);
		assertEquals(0, outputBuffer.position());
		assertEquals(0, outputBuffer.getByteBuffer().position());
		outputBuffer.setPosition(5);
		assertEquals(5, outputBuffer.position());
		outputBuffer.writeInt(10);

		ByteBuffer byteBuffer = outputBuffer.getByteBuffer().duplicate();
		((Buffer) byteBuffer).flip();

		ByteBufferInput inputBuffer = new ByteBufferInput(byteBuffer);
		inputBuffer.skip(5);
		assertEquals(5, byteBuffer.position());
		assertEquals(10, inputBuffer.readInt());
		assertEquals(9, byteBuffer.position());
	}
	
	@Test
	void testOverflow () {
		ByteBufferOutput buffer = new ByteBufferOutput(1);
		buffer.writeByte(51);
		KryoBufferOverflowException thrown = assertThrows(
			KryoBufferOverflowException.class,
			() -> buffer.writeByte(65),
			"Exception expected but none thrown"
		);

		assertTrue(thrown.getMessage().startsWith("Buffer overflow"));
	}

	@Test
	void testUnderflow () {
		ByteBufferInput buffer = new ByteBufferInput(1);
	
		KryoBufferUnderflowException thrown = assertThrows(
			KryoBufferUnderflowException.class,
			() -> buffer.readBytes(2),
			"Exception expected but none thrown"
		);

		assertTrue(thrown.getMessage().equals("Buffer underflow."));
	}

	@Test
	void testStrings () throws IOException {
		runStringTest(1);
		runStringTest(2);
		runStringTest(127);
		runStringTest(256);
		runStringTest(1024 * 1023);
		runStringTest(1024 * 1024);
		runStringTest(1024 * 1025);
		runStringTest(1024 * 1026);
		runStringTest(1024 * 1024 * 2);
	}

	private void runStringTest (int length) throws IOException {
		Output write = new ByteBufferOutput(1024, -1);
		StringBuilder buffer = new StringBuilder();
		for (int i = 0; i < length; i++)
			buffer.append((char)i);

		String value = buffer.toString();
		write.writeString(value);
		write.writeString(value);
		Input read = new ByteBufferInput(write.toBytes());
		assertEquals(value, read.readString());
		assertEquals(value, read.readStringBuilder().toString());

		write.reset();
		write.writeString(buffer.toString());
		write.writeString(buffer.toString());
		read = new ByteBufferInput(write.toBytes());
		assertEquals(value, read.readString());
		assertEquals(value, read.readStringBuilder().toString());

		if (length <= 127) {
			write.reset();
			write.writeAscii(value);
			write.writeAscii(value);
			read = new ByteBufferInput(write.toBytes());
			assertEquals(value, read.readString());
			assertEquals(value, read.readStringBuilder().toString());
		}
	}

	@Test
	void testFlush () {
		// Heap buffers (also with an array offset) and direct buffers are written to the stream, which is flushed.
		byte[] bytes = new byte[20];
		for (int i = 0; i < bytes.length; i++)
			bytes[i] = (byte)i;
		for (ByteBuffer buffer : new ByteBuffer[] {ByteBuffer.allocate(8), ByteBuffer.wrap(new byte[12], 2, 8).slice(),
			ByteBuffer.allocateDirect(8)}) {
			int[] flushes = {0};
			ByteArrayOutputStream stream = new ByteArrayOutputStream() {
				public void flush () {
					flushes[0]++;
				}
			};
			ByteBufferOutput output = new ByteBufferOutput(buffer);
			output.setOutputStream(stream);
			output.writeBytes(bytes);
			output.flush();
			assertArrayEquals(bytes, stream.toByteArray());
			assertEquals(3, flushes[0]);
		}
	}

	@Test
	void testConstructorOffsetCount () {
		ByteBufferInput input = new ByteBufferInput(new byte[] {1, 2, 3, 4, 5}, 1, 3);
		assertEquals(3, input.limit());
		assertArrayEquals(new byte[] {2, 3, 4}, input.readBytes(3));
		assertTrue(input.end());
	}

	@Test
	void testSetBufferOffsetCount () {
		// The buffer holds the count bytes from offset, like the ByteBufferInput constructor.
		ByteBufferOutput output = new ByteBufferOutput();
		output.setBuffer(new byte[] {1, 2, 3, 4, 5}, 1, 3);
		assertEquals(0, output.position());
		assertEquals(3, output.getMaxCapacity());
		ByteBuffer buffer = output.getByteBuffer();
		assertEquals(3, buffer.capacity());
		assertEquals(3, buffer.limit());
		assertEquals(2, buffer.get(0));
		assertEquals(4, buffer.get(2));
		output.writeBytes(new byte[] {6, 7, 8});
		assertArrayEquals(new byte[] {6, 7, 8}, output.toBytes());
	}

	@Test
	void testWriteAsciiFullBuffer () {
		// Writing ASCII to a full buffer must make room instead of looping forever.
		String value = "abcdefghijklmnopqrstuvwxyz0123456789";
		assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
			ByteArrayOutputStream stream = new ByteArrayOutputStream();
			ByteBufferOutput output = new ByteBufferOutput(stream, 1);
			output.writeByte(1);
			output.writeAscii(value);
			output.flush();
			Input input = new Input(stream.toByteArray());
			assertEquals(1, input.readByte());
			assertEquals(value, input.readString());

			output = new ByteBufferOutput(0, -1);
			output.writeAscii(value);
			assertEquals(value, new Input(output.toBytes()).readString());
		});
	}
}
