package ar.edu.itba.paw.webapp.representation;

import java.net.URI;

import javax.ws.rs.core.UriInfo;

/**
 * That a student marked a tutor as favorite ({@link ApiMediaTypes#FAVORITE}): only the pair, as
 * links. The favorites themselves are listed as tutors, with {@code GET /tutors?favoritedBy=}.
 */
public class FavoriteRepresentation {

    private URI self;
    private URI student;
    private URI tutor;

    public FavoriteRepresentation() {
        // For MOXy.
    }

    public static FavoriteRepresentation of(final UriInfo uriInfo, final long studentId, final long tutorId) {
        final FavoriteRepresentation representation = new FavoriteRepresentation();
        representation.self = self(uriInfo, studentId, tutorId);
        representation.student = uriInfo.getBaseUriBuilder().path(ApiPaths.USERS)
                .path(String.valueOf(studentId)).build();
        representation.tutor = uriInfo.getBaseUriBuilder().path(ApiPaths.TUTORS)
                .path(String.valueOf(tutorId)).build();
        return representation;
    }

    /** {@code /favorites/{studentId},{tutorId}}: a favorite is the pair, so the pair is its id. */
    public static URI self(final UriInfo uriInfo, final long studentId, final long tutorId) {
        return uriInfo.getBaseUriBuilder().path(ApiPaths.FAVORITES)
                .path(studentId + "," + tutorId).build();
    }

    public URI getSelf() { return self; }
    public void setSelf(final URI self) { this.self = self; }

    public URI getStudent() { return student; }
    public void setStudent(final URI student) { this.student = student; }

    public URI getTutor() { return tutor; }
    public void setTutor(final URI tutor) { this.tutor = tutor; }
}
