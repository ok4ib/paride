package com.ok4ib.paride.io;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * A specialized FilterInputStream that strictly enforces a maximum byte size limit 
 * by throwing an IOException immediately when the threshold is crossed, 
 * preventing DoS attacks and memory exhaustion.
 */
public class SizeLimitedInputStream extends FilterInputStream {
    private final long maxSize;
    private long totalBytesRead = 0;

    public SizeLimitedInputStream(InputStream in, long maxSize) {
        super(in);
        this.maxSize = maxSize;
    }

    @Override
    public int read() throws IOException {
        int b = super.read();
        if (b != -1) {
            checkLimit(1);
        }
        return b;
    }

    @Override
    public int read(byte[] b, int off, int len) throws IOException {
        int bytesRead = super.read(b, off, len);
        if (bytesRead != -1) {
            checkLimit(bytesRead);
        }
        return bytesRead;
    }

    private void checkLimit(long readNow) throws InputStreamSizeExceededException {
        totalBytesRead += readNow;
        if (totalBytesRead > maxSize) {
            throw new InputStreamSizeExceededException(this.maxSize, this.totalBytesRead);
        }
    }
    
    public long getMaxSize() {
        return maxSize;
    }

    public long getTotalBytesRead() {
        return totalBytesRead;
    }
}