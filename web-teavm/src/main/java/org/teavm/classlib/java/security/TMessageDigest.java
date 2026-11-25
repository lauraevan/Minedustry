package org.teavm.classlib.java.security;

import java.security.NoSuchAlgorithmException;
import java.util.Arrays;

/**
 * java.security.MessageDigest for the browser, absent from TeaVM 0.15's class library.
 * Arc only requests SHA-256 (Strings.sha256, Streams/Fi hashing), so that is the one
 * algorithm provided; anything else reports NoSuchAlgorithmException like a JRE without it.
 */
public abstract class TMessageDigest{
    private final String algorithm;

    protected TMessageDigest(String algorithm){ this.algorithm = algorithm; }

    public static TMessageDigest getInstance(String algorithm) throws NoSuchAlgorithmException{
        if(algorithm != null && (algorithm.equalsIgnoreCase("SHA-256") || algorithm.equalsIgnoreCase("SHA256"))){
            return new Sha256();
        }
        throw new NoSuchAlgorithmException(algorithm + " MessageDigest not available");
    }

    public final String getAlgorithm(){ return algorithm; }
    public final int getDigestLength(){ return engineGetDigestLength(); }

    public void update(byte input){ engineUpdate(new byte[]{input}, 0, 1); }
    public void update(byte[] input){ engineUpdate(input, 0, input.length); }
    public void update(byte[] input, int offset, int len){ engineUpdate(input, offset, len); }

    public byte[] digest(){
        byte[] out = engineDigest();
        engineReset();
        return out;
    }

    public byte[] digest(byte[] input){
        update(input);
        return digest();
    }

    public void reset(){ engineReset(); }

    public static boolean isEqual(byte[] a, byte[] b){ return Arrays.equals(a, b); }

    protected abstract int engineGetDigestLength();
    protected abstract void engineUpdate(byte[] input, int offset, int len);
    protected abstract byte[] engineDigest();
    protected abstract void engineReset();

    static final class Sha256 extends TMessageDigest{
        private static final int[] K = {
            0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
            0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
            0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
            0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
            0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
            0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
            0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
            0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2
        };

        private final int[] h = new int[8];
        private final int[] w = new int[64];
        private final byte[] block = new byte[64];
        private int blockLen;
        private long totalBytes;

        Sha256(){
            super("SHA-256");
            engineReset();
        }

        @Override protected int engineGetDigestLength(){ return 32; }

        @Override protected void engineReset(){
            h[0] = 0x6a09e667; h[1] = 0xbb67ae85; h[2] = 0x3c6ef372; h[3] = 0xa54ff53a;
            h[4] = 0x510e527f; h[5] = 0x9b05688c; h[6] = 0x1f83d9ab; h[7] = 0x5be0cd19;
            blockLen = 0;
            totalBytes = 0;
        }

        @Override protected void engineUpdate(byte[] input, int offset, int len){
            totalBytes += len;
            for(int i = 0; i < len; i++){
                block[blockLen++] = input[offset + i];
                if(blockLen == 64){
                    compress();
                    blockLen = 0;
                }
            }
        }

        @Override protected byte[] engineDigest(){
            long bits = totalBytes * 8;
            block[blockLen++] = (byte)0x80;
            if(blockLen > 56){
                while(blockLen < 64) block[blockLen++] = 0;
                compress();
                blockLen = 0;
            }
            while(blockLen < 56) block[blockLen++] = 0;
            for(int i = 7; i >= 0; i--) block[blockLen++] = (byte)(bits >>> (i * 8));
            compress();
            byte[] out = new byte[32];
            for(int i = 0; i < 8; i++){
                out[i * 4] = (byte)(h[i] >>> 24);
                out[i * 4 + 1] = (byte)(h[i] >>> 16);
                out[i * 4 + 2] = (byte)(h[i] >>> 8);
                out[i * 4 + 3] = (byte)h[i];
            }
            return out;
        }

        private void compress(){
            for(int i = 0; i < 16; i++){
                w[i] = (block[i * 4] & 0xff) << 24 | (block[i * 4 + 1] & 0xff) << 16 | (block[i * 4 + 2] & 0xff) << 8 | (block[i * 4 + 3] & 0xff);
            }
            for(int i = 16; i < 64; i++){
                int s0 = Integer.rotateRight(w[i - 15], 7) ^ Integer.rotateRight(w[i - 15], 18) ^ (w[i - 15] >>> 3);
                int s1 = Integer.rotateRight(w[i - 2], 17) ^ Integer.rotateRight(w[i - 2], 19) ^ (w[i - 2] >>> 10);
                w[i] = w[i - 16] + s0 + w[i - 7] + s1;
            }
            int a = h[0], b = h[1], c = h[2], d = h[3], e = h[4], f = h[5], g = h[6], hh = h[7];
            for(int i = 0; i < 64; i++){
                int s1 = Integer.rotateRight(e, 6) ^ Integer.rotateRight(e, 11) ^ Integer.rotateRight(e, 25);
                int ch = (e & f) ^ (~e & g);
                int t1 = hh + s1 + ch + K[i] + w[i];
                int s0 = Integer.rotateRight(a, 2) ^ Integer.rotateRight(a, 13) ^ Integer.rotateRight(a, 22);
                int maj = (a & b) ^ (a & c) ^ (b & c);
                int t2 = s0 + maj;
                hh = g; g = f; f = e; e = d + t1; d = c; c = b; b = a; a = t1 + t2;
            }
            h[0] += a; h[1] += b; h[2] += c; h[3] += d; h[4] += e; h[5] += f; h[6] += g; h[7] += hh;
        }
    }
}
