package mindustry.web.teavm.substitute.arc.util;

import arc.util.ArcRuntimeException;

import arc.struct.*;

import java.nio.*;

/**
 * TeaVM browser substitution for arc.util.Buffers, generated from the pinned Arc source: the public API
 * is unchanged and only the JNI natives (malloc/free/memcpy) are replaced with Java on top of TeaVM's
 * heap-backed NIO buffers. Offsets follow the JNI originals: array offsets are in elements, buffer
 * offsets and lengths are in bytes, and multi-byte values use the buffers' native byte order.
 *
 * Class with static helper methods to increase the speed of array/direct buffer and direct buffer/direct buffer transfers
 * @author mzechner, xoppa
 */
public final class Buffers{
    static final Seq<ByteBuffer> unsafeBuffers = new Seq<>();
    static int allocatedUnsafe = 0;

    /**
     * Copies numFloats floats from src starting at offset to dst. Dst is assumed to be a direct {@link Buffer}. The method will
     * crash if that is not the case. The position and limit of the buffer are ignored, the copy is placed at position 0 in the
     * buffer. After the copying process the position of the buffer is set to 0 and its limit is set to numFloats * 4 if it is a
     * ByteBuffer and numFloats if it is a FloatBuffer. In case the Buffer is neither a ByteBuffer nor a FloatBuffer the limit is
     * not set. This is an expert method, use at your own risk.
     * @param src the source array
     * @param dst the destination buffer, has to be a direct Buffer
     * @param numFloats the number of floats to copy
     * @param offset the offset in src to start copying from
     */
    public static void copy(float[] src, Buffer dst, int numFloats, int offset){
        if(dst instanceof ByteBuffer)
            dst.limit(numFloats << 2);
        else if(dst instanceof FloatBuffer) dst.limit(numFloats);

        copyJni(src, dst, numFloats, offset);
        dst.position(0);
    }

    /**
     * Copies the contents of src to dst, starting from src[srcOffset], copying numElements elements. The {@link Buffer}
     * instance's {@link Buffer#position()} is used to define the offset into the Buffer itself. The position will stay the same,
     * the limit will be set to position + numElements. <b>The Buffer must be a direct Buffer with native byte order. No error
     * checking is performed</b>.
     * @param src the source array.
     * @param srcOffset the offset into the source array.
     * @param dst the destination Buffer, its position is used as an offset.
     * @param numElements the number of elements to copy.
     */
    public static void copy(byte[] src, int srcOffset, Buffer dst, int numElements){
        dst.limit(dst.position() + bytesToElements(dst, numElements));
        copyJni(src, srcOffset, dst, positionInBytes(dst), numElements);
    }

    /**
     * Copies the contents of src to dst, starting from src[srcOffset], copying numElements elements. The {@link Buffer}
     * instance's {@link Buffer#position()} is used to define the offset into the Buffer itself. The position will stay the same,
     * the limit will be set to position + numElements. <b>The Buffer must be a direct Buffer with native byte order. No error
     * checking is performed</b>.
     * @param src the source array.
     * @param srcOffset the offset into the source array.
     * @param dst the destination Buffer, its position is used as an offset.
     * @param numElements the number of elements to copy.
     */
    public static void copy(short[] src, int srcOffset, Buffer dst, int numElements){
        dst.limit(dst.position() + bytesToElements(dst, numElements << 1));
        copyJni(src, srcOffset, dst, positionInBytes(dst), numElements << 1);
    }

    /**
     * Copies the contents of src to dst, starting from src[srcOffset], copying numElements elements. The {@link Buffer}
     * instance's {@link Buffer#position()} is used to define the offset into the Buffer itself. The position and limit will stay
     * the same. <b>The Buffer must be a direct Buffer with native byte order. No error checking is performed</b>.
     * @param src the source array.
     * @param srcOffset the offset into the source array.
     * @param numElements the number of elements to copy.
     * @param dst the destination Buffer, its position is used as an offset.
     */
    public static void copy(float[] src, int srcOffset, int numElements, Buffer dst){
        copyJni(src, srcOffset, dst, positionInBytes(dst), numElements << 2);
    }

    /**
     * Copies the contents of src to dst, starting from src[srcOffset], copying numElements elements. The {@link Buffer}
     * instance's {@link Buffer#position()} is used to define the offset into the Buffer itself. The position will stay the same,
     * the limit will be set to position + numElements. <b>The Buffer must be a direct Buffer with native byte order. No error
     * checking is performed</b>.
     * @param src the source array.
     * @param srcOffset the offset into the source array.
     * @param dst the destination Buffer, its position is used as an offset.
     * @param numElements the number of elements to copy.
     */
    public static void copy(int[] src, int srcOffset, Buffer dst, int numElements){
        dst.limit(dst.position() + bytesToElements(dst, numElements << 2));
        copyJni(src, srcOffset, dst, positionInBytes(dst), numElements << 2);
    }

    /**
     * Copies the contents of src to dst, starting from src[srcOffset], copying numElements elements. The {@link Buffer}
     * instance's {@link Buffer#position()} is used to define the offset into the Buffer itself. The position will stay the same,
     * the limit will be set to position + numElements. <b>The Buffer must be a direct Buffer with native byte order. No error
     * checking is performed</b>.
     * @param src the source array.
     * @param srcOffset the offset into the source array.
     * @param dst the destination Buffer, its position is used as an offset.
     * @param numElements the number of elements to copy.
     */
    public static void copy(float[] src, int srcOffset, Buffer dst, int numElements){
        dst.limit(dst.position() + bytesToElements(dst, numElements << 2));
        copyJni(src, srcOffset, dst, positionInBytes(dst), numElements << 2);
    }

    /**
     * Copies the contents of src to dst, starting from the current position of src, copying numElements elements (using the data
     * type of src, no matter the datatype of dst). The dst {@link Buffer#position()} is used as the writing offset. The position
     * of both Buffers will stay the same. The limit of the src Buffer will stay the same. The limit of the dst Buffer will be set
     * to dst.position() + numElements, where numElements are translated to the number of elements appropriate for the dst Buffer
     * data type. <b>The Buffers must be direct Buffers with native byte order. No error checking is performed</b>.
     * @param src the source Buffer.
     * @param dst the destination Buffer.
     * @param numElements the number of elements to copy.
     */
    public static void copy(Buffer src, Buffer dst, int numElements){
        int numBytes = elementsToBytes(src, numElements);
        dst.limit(dst.position() + bytesToElements(dst, numBytes));
        copyJni(src, positionInBytes(src), dst, positionInBytes(dst), numBytes);
    }

    private static int positionInBytes(Buffer dst){
        return dst.position() << elementShift(dst);
    }

    private static int bytesToElements(Buffer dst, int bytes){
        return bytes >>> elementShift(dst);
    }

    private static int elementsToBytes(Buffer dst, int elements){
        return elements << elementShift(dst);
    }

    private static int elementShift(Buffer dst){
        if(dst instanceof ByteBuffer)
            return 0;
        else if(dst instanceof ShortBuffer || dst instanceof CharBuffer)
            return 1;
        else if(dst instanceof IntBuffer)
            return 2;
        else if(dst instanceof LongBuffer)
            return 3;
        else if(dst instanceof FloatBuffer)
            return 2;
        else if(dst instanceof DoubleBuffer)
            return 3;
        else
            throw new ArcRuntimeException("Can't copy to a " + dst.getClass().getName() + " instance");
    }

    public static FloatBuffer newFloatBuffer(int numFloats){
        ByteBuffer buffer = ByteBuffer.allocateDirect(numFloats * 4);
        buffer.order(ByteOrder.nativeOrder());
        return buffer.asFloatBuffer();
    }

    public static ShortBuffer newShortBuffer(int numShorts){
        ByteBuffer buffer = ByteBuffer.allocateDirect(numShorts * 2);
        buffer.order(ByteOrder.nativeOrder());
        return buffer.asShortBuffer();
    }

    public static ByteBuffer newByteBuffer(int numBytes){
        ByteBuffer buffer = ByteBuffer.allocateDirect(numBytes);
        buffer.order(ByteOrder.nativeOrder());
        return buffer;
    }

    public static IntBuffer newIntBuffer(int numInts){
        ByteBuffer buffer = ByteBuffer.allocateDirect(numInts * 4);
        buffer.order(ByteOrder.nativeOrder());
        return buffer.asIntBuffer();
    }

    public static void disposeUnsafeByteBuffer(ByteBuffer buffer){
        int size = buffer.capacity();
        synchronized(unsafeBuffers){
            if(!unsafeBuffers.remove(buffer, true))
                throw new IllegalArgumentException("buffer not allocated with newUnsafeByteBuffer or already disposed");
        }
        allocatedUnsafe -= size;
        freeMemory(buffer);
    }

    public static boolean isUnsafeByteBuffer(ByteBuffer buffer){
        synchronized(unsafeBuffers){
            return unsafeBuffers.contains(buffer, true);
        }
    }

    /**
     * Allocates a new direct ByteBuffer from native heap memory using the native byte order. Needs to be disposed with
     * {@link #disposeUnsafeByteBuffer(ByteBuffer)}.
     */
    public static ByteBuffer newUnsafeByteBuffer(int numBytes){
        ByteBuffer buffer = newDisposableByteBuffer(numBytes);
        buffer.order(ByteOrder.nativeOrder());
        allocatedUnsafe += numBytes;
        synchronized(unsafeBuffers){
            unsafeBuffers.add(buffer);
        }
        return buffer;
    }

    /**
     * Returns the address of the Buffer, it assumes it is an unsafe buffer.
     * @param buffer The Buffer to ask the address for.
     * @return the address of the Buffer.
     */
    public static long getUnsafeBufferAddress(Buffer buffer){
        return getBufferAddress(buffer) + buffer.position();
    }

    /**
     * Registers the given ByteBuffer as an unsafe ByteBuffer. The ByteBuffer must have been allocated in native code, pointing to
     * a memory region allocated via malloc. Needs to be disposed with {@link #disposeUnsafeByteBuffer(ByteBuffer)}.
     * @param buffer the {@link ByteBuffer} to register
     * @return the ByteBuffer passed to the method
     */
    public static ByteBuffer newUnsafeByteBuffer(ByteBuffer buffer){
        allocatedUnsafe += buffer.capacity();
        synchronized(unsafeBuffers){
            unsafeBuffers.add(buffer);
        }
        return buffer;
    }

    /** @return the number of bytes allocated with {@link #newUnsafeByteBuffer(int)} */
    public static int getAllocatedBytesUnsafe(){
        return allocatedUnsafe;
    }

    // ---- Java replacements for the original JNI natives ------------------------------------

    private static final ByteOrder nativeOrder = ByteOrder.nativeOrder();

    private static void freeMemory(ByteBuffer buffer){
        // garbage collected in the browser
    }

    private static ByteBuffer newDisposableByteBuffer(int numBytes){
        return ByteBuffer.allocateDirect(numBytes);
    }

    private static long getBufferAddress(Buffer buffer){
        return 0L; // there are no native addresses in a browser
    }

    private static void clear(ByteBuffer buffer, int numBytes){
        for(int i = 0; i < numBytes; i++) buffer.put(i, (byte)0);
    }

    private static void copyJni(float[] src, Buffer dst, int numFloats, int offset){
        copyJni(src, offset, dst, 0, numFloats << 2);
    }

    private static void copyJni(byte[] src, int srcOffset, Buffer dst, int dstOffset, int numBytes){
        if(dst instanceof ByteBuffer){
            ByteBuffer d = ((ByteBuffer)dst).duplicate();
            d.clear();
            d.position(dstOffset);
            d.put(src, srcOffset, numBytes);
            return;
        }
        for(int i = 0; i < numBytes; i++) putByte(dst, dstOffset + i, src[srcOffset + i]);
    }

    private static void copyJni(short[] src, int srcOffset, Buffer dst, int dstOffset, int numBytes){
        int count = numBytes >> 1;
        if(dst instanceof ShortBuffer && (dstOffset & 1) == 0){
            ShortBuffer d = ((ShortBuffer)dst).duplicate();
            d.clear();
            d.position(dstOffset >> 1);
            d.put(src, srcOffset, count);
            return;
        }
        if(dst instanceof ByteBuffer){
            ByteBuffer d = ((ByteBuffer)dst).duplicate().order(((ByteBuffer)dst).order());
            for(int i = 0; i < count; i++) d.putShort(dstOffset + (i << 1), src[srcOffset + i]);
            return;
        }
        for(int i = 0; i < count; i++){
            short v = src[srcOffset + i];
            putMultiByte(dst, dstOffset + (i << 1), v & 0xffffL, 2);
        }
    }

    private static void copyJni(int[] src, int srcOffset, Buffer dst, int dstOffset, int numBytes){
        int count = numBytes >> 2;
        if(dst instanceof IntBuffer && (dstOffset & 3) == 0){
            IntBuffer d = ((IntBuffer)dst).duplicate();
            d.clear();
            d.position(dstOffset >> 2);
            d.put(src, srcOffset, count);
            return;
        }
        if(dst instanceof FloatBuffer && (dstOffset & 3) == 0){
            FloatBuffer d = (FloatBuffer)dst;
            int base = dstOffset >> 2;
            for(int i = 0; i < count; i++) d.put(base + i, Float.intBitsToFloat(src[srcOffset + i]));
            return;
        }
        if(dst instanceof ByteBuffer){
            ByteBuffer d = ((ByteBuffer)dst).duplicate().order(((ByteBuffer)dst).order());
            for(int i = 0; i < count; i++) d.putInt(dstOffset + (i << 2), src[srcOffset + i]);
            return;
        }
        for(int i = 0; i < count; i++) putMultiByte(dst, dstOffset + (i << 2), src[srcOffset + i] & 0xffffffffL, 4);
    }

    private static void copyJni(float[] src, int srcOffset, Buffer dst, int dstOffset, int numBytes){
        int count = numBytes >> 2;
        if(dst instanceof FloatBuffer && (dstOffset & 3) == 0){
            FloatBuffer d = ((FloatBuffer)dst).duplicate();
            d.clear();
            d.position(dstOffset >> 2);
            d.put(src, srcOffset, count);
            return;
        }
        if(dst instanceof IntBuffer && (dstOffset & 3) == 0){
            IntBuffer d = (IntBuffer)dst;
            int base = dstOffset >> 2;
            for(int i = 0; i < count; i++) d.put(base + i, Float.floatToRawIntBits(src[srcOffset + i]));
            return;
        }
        if(dst instanceof ByteBuffer){
            ByteBuffer d = ((ByteBuffer)dst).duplicate().order(((ByteBuffer)dst).order());
            for(int i = 0; i < count; i++) d.putFloat(dstOffset + (i << 2), src[srcOffset + i]);
            return;
        }
        for(int i = 0; i < count; i++) putMultiByte(dst, dstOffset + (i << 2), Float.floatToRawIntBits(src[srcOffset + i]) & 0xffffffffL, 4);
    }

    public static void copyJni(Buffer src, int srcOffset, Buffer dst, int dstOffset, int numBytes){
        int shift = elementShift(src);
        if(shift == elementShift(dst) && src.getClass() == dst.getClass() && ((srcOffset | dstOffset | numBytes) & ((1 << shift) - 1)) == 0){
            int s = srcOffset >> shift, d = dstOffset >> shift, n = numBytes >> shift;
            if(src instanceof ByteBuffer){ ByteBuffer a = (ByteBuffer)src, b = (ByteBuffer)dst; for(int i = 0; i < n; i++) b.put(d + i, a.get(s + i)); return; }
            if(src instanceof FloatBuffer){ FloatBuffer a = (FloatBuffer)src, b = (FloatBuffer)dst; for(int i = 0; i < n; i++) b.put(d + i, a.get(s + i)); return; }
            if(src instanceof ShortBuffer){ ShortBuffer a = (ShortBuffer)src, b = (ShortBuffer)dst; for(int i = 0; i < n; i++) b.put(d + i, a.get(s + i)); return; }
            if(src instanceof IntBuffer){ IntBuffer a = (IntBuffer)src, b = (IntBuffer)dst; for(int i = 0; i < n; i++) b.put(d + i, a.get(s + i)); return; }
        }
        for(int i = 0; i < numBytes; i++) putByte(dst, dstOffset + i, getByte(src, srcOffset + i));
    }

    /** Reads byte {@code index} of a buffer's contents, honouring the native layout of typed buffers. */
    private static byte getByte(Buffer buffer, int index){
        if(buffer instanceof ByteBuffer) return ((ByteBuffer)buffer).get(index);
        int shift = elementShift(buffer), size = 1 << shift, element = index >> shift, b = index & (size - 1);
        long bits;
        if(buffer instanceof ShortBuffer) bits = ((ShortBuffer)buffer).get(element) & 0xffffL;
        else if(buffer instanceof CharBuffer) bits = ((CharBuffer)buffer).get(element);
        else if(buffer instanceof IntBuffer) bits = ((IntBuffer)buffer).get(element) & 0xffffffffL;
        else if(buffer instanceof FloatBuffer) bits = Float.floatToRawIntBits(((FloatBuffer)buffer).get(element)) & 0xffffffffL;
        else if(buffer instanceof LongBuffer) bits = ((LongBuffer)buffer).get(element);
        else bits = Double.doubleToRawLongBits(((DoubleBuffer)buffer).get(element));
        int byteShift = nativeOrder == ByteOrder.LITTLE_ENDIAN ? b * 8 : (size - 1 - b) * 8;
        return (byte)(bits >>> byteShift);
    }

    /** Writes byte {@code index} of a buffer's contents, honouring the native layout of typed buffers. */
    private static void putByte(Buffer buffer, int index, byte value){
        if(buffer instanceof ByteBuffer){
            ((ByteBuffer)buffer).put(index, value);
            return;
        }
        int shift = elementShift(buffer), size = 1 << shift, element = index >> shift, b = index & (size - 1);
        int byteShift = nativeOrder == ByteOrder.LITTLE_ENDIAN ? b * 8 : (size - 1 - b) * 8;
        long mask = 0xffL << byteShift, v = (value & 0xffL) << byteShift;
        if(buffer instanceof ShortBuffer){ ShortBuffer s = (ShortBuffer)buffer; s.put(element, (short)((s.get(element) & ~mask) | v)); }
        else if(buffer instanceof CharBuffer){ CharBuffer s = (CharBuffer)buffer; s.put(element, (char)((s.get(element) & ~mask) | v)); }
        else if(buffer instanceof IntBuffer){ IntBuffer s = (IntBuffer)buffer; s.put(element, (int)((s.get(element) & ~mask) | v)); }
        else if(buffer instanceof FloatBuffer){ FloatBuffer s = (FloatBuffer)buffer; s.put(element, Float.intBitsToFloat((int)((Float.floatToRawIntBits(s.get(element)) & ~mask) | v))); }
        else if(buffer instanceof LongBuffer){ LongBuffer s = (LongBuffer)buffer; s.put(element, (s.get(element) & ~mask) | v); }
        else{ DoubleBuffer s = (DoubleBuffer)buffer; s.put(element, Double.longBitsToDouble((Double.doubleToRawLongBits(s.get(element)) & ~mask) | v)); }
    }

    private static void putMultiByte(Buffer dst, int byteOffset, long bits, int size){
        for(int b = 0; b < size; b++){
            int shift = nativeOrder == ByteOrder.LITTLE_ENDIAN ? b * 8 : (size - 1 - b) * 8;
            putByte(dst, byteOffset + b, (byte)(bits >>> shift));
        }
    }
}
