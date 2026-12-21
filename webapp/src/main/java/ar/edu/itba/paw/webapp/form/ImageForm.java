package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.NotNull;

import org.glassfish.jersey.media.multipart.FormDataParam;

import ar.edu.itba.paw.model.dto.FileContentDTO;
import ar.edu.itba.paw.webapp.form.validation.UploadedFile;

/**
 * An image upload: a {@code multipart/form-data} request with the image in its {@code file} part.
 * {@code @FormDataParam} goes after the constraints: Jersey takes the last annotation it does not
 * know as the field's source, so with a constraint last it would not find the part.
 */
public class ImageForm {

    @NotNull(message = "{api.validation.file.required}")
    @UploadedFile(UploadedFile.Kind.IMAGE)
    @FormDataParam("file")
    private byte[] file;

    /** The image with the type its bytes show; only called once the form is valid. */
    public FileContentDTO toContent() {
        return UploadedFile.Kind.IMAGE.toContent(file);
    }

    public byte[] getFile() { return file; }
    public void setFile(final byte[] file) { this.file = file; }
}
