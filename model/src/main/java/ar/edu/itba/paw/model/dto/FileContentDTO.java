package ar.edu.itba.paw.model.dto;

/**
 * An uploaded file that is not stored yet: its bytes and the MIME type they were
 * recognized as. Whoever receives the upload detects the type from the bytes
 * (the {@code Content-Type} a client declares is not trustworthy); from here
 * on the type is only stored and served back.
 */
public class FileContentDTO {

    private final byte[] bytes;
    private final String contentType;

    public FileContentDTO(final byte[] bytes, final String contentType) {
        this.bytes = bytes;
        this.contentType = contentType;
    }

    public byte[] getBytes() { return bytes; }
    public String getContentType() { return contentType; }

    @Override
    public String toString() {
        return "FileContentDTO{contentType=" + contentType + ", size=" + bytes.length + "}";
    }
}
