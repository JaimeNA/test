package ar.edu.itba.paw.webapp.providers;

import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.ext.Provider;

import ar.edu.itba.paw.webapp.form.validation.UploadedFile;

/**
 * Refuses an upload by its declared size, before any of it is read: otherwise a huge request
 * would be read whole before validation runs. The cut sits well above {@link UploadedFile#MAX_BYTES},
 * so a file only a bit too big still reaches its validator and comes back as an error on its field.
 */
@Provider
public class UploadSizeFilter implements ContainerRequestFilter {

    /** The file plus the rest of the multipart request, with room to spare. */
    public static final long MAX_REQUEST_BYTES = 2 * UploadedFile.MAX_BYTES;

    @Override
    public void filter(final ContainerRequestContext request) {
        if (!MediaType.MULTIPART_FORM_DATA_TYPE.isCompatible(request.getMediaType())) {
            return;
        }
        final int length = request.getLength();
        if (length < 0 || length > MAX_REQUEST_BYTES) {
            throw new UploadTooLargeException(length < 0);
        }
    }
}
