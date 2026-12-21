package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.NotNull;

import org.glassfish.jersey.media.multipart.FormDataParam;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.dto.FileContentDTO;
import ar.edu.itba.paw.webapp.form.validation.EnumName;
import ar.edu.itba.paw.webapp.form.validation.UploadedFile;

/**
 * A certificate upload: a {@code multipart/form-data} request with the language it backs, by its
 * code ({@code EN}), and the file, a PDF or an image. {@code @FormDataParam} goes after the
 * constraints: Jersey takes the last annotation it does not know as the field's source.
 */
public class CertificateForm {

    @NotNull(message = "{api.validation.certificate.language.required}")
    @EnumName(Language.class)
    @FormDataParam("language")
    private String language;

    @NotNull(message = "{api.validation.file.required}")
    @UploadedFile(UploadedFile.Kind.DOCUMENT)
    @FormDataParam("file")
    private byte[] file;

    /** The file with the type its bytes show; only called once the form is valid. */
    public FileContentDTO toContent() {
        return UploadedFile.Kind.DOCUMENT.toContent(file);
    }

    /** The language by its code; only called once the form is valid. */
    public Language getLanguage() { return Language.valueOf(language); }
    public void setLanguage(final String language) { this.language = language; }

    public byte[] getFile() { return file; }
    public void setFile(final byte[] file) { this.file = file; }
}
