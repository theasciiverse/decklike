package decklike.data;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;

@SuppressWarnings("NullableProblems")
public class SafeOutputStream extends FileOutputStream {
    private static final Logger LOGGER = LogManager.getLogger();
    private int writes = 0;
    private int totalLength = 0;

    public SafeOutputStream(File file) throws FileNotFoundException {
        super(file);
    }

    @Override
    public void write(byte[] b) throws IOException {
        if(b.length > 1073741824) {
            LOGGER.error("Attempted to serialiaze a file exceeding one gigabyte! Failing process.");
            return;
        }
        super.write(b);
    }


    @Override
    public void write(int b) throws IOException {
        if(writes > 999) {
            return;
        }
        super.write(b);
        writes++;
    }

    @Override
    public void write(byte[] b, int off, int len) throws IOException {
        totalLength += len;
        if(totalLength > 1073741824) {
            LOGGER.error("Attempted to serialiaze a file exceeding one gigabyte! Failing process.");
            return;
        } else if(writes > 100) {
            return;
        } else if(b == null) {
            return;
        }
        super.write(b, off, len);
    }
}
