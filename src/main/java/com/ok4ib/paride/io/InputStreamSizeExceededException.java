package com.ok4ib.paride.io;

import java.io.IOException;

public class InputStreamSizeExceededException extends IOException{
	private final long maxSize;
    private final long bytesRead;
    
	private static final long serialVersionUID = 1L;
	
	public InputStreamSizeExceededException(long maxSize, long bytesRead) {
		super(String.format("Limit exceeded: %d bytes read, maximum allowed is %d", bytesRead, maxSize));
        this.maxSize = maxSize;
        this.bytesRead = bytesRead;
    }

    public long getMaxSize() {
        return maxSize;
    }

    public long getBytesRead() {
        return bytesRead;
    }

}
