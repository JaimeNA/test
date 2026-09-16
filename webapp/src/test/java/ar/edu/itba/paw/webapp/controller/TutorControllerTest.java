package ar.edu.itba.paw.webapp.controller;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.EnumSet;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Page;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorPublication;
import ar.edu.itba.paw.model.TutorSearchCriteria;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.exceptions.TutorNotFoundException;
import ar.edu.itba.paw.services.NeighborhoodService;
import ar.edu.itba.paw.services.RoleService;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.webapp.auth.SessionPrincipalRefresher;
import ar.edu.itba.paw.webapp.form.TutorProfileForm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class TutorControllerTest {

    private static final long TUTOR_ID = 7L;
    private static final User CURRENT_USER = new User(TUTOR_ID, "ana@mail.com", "hash", "Ana", null, "es",
            "America/Argentina/Buenos_Aires", OffsetDateTime.now());

    /** Same fake-over-mock choice as TutorServiceImplTest: real state, no verify(). */
    private static final class FakeTutorService implements TutorService {
        private Tutor published;
        private boolean updateProfileCalled;
        private TutorPublication updateProfileCalledWith;

        @Override
        public Tutor publish(final long userId, final TutorPublication publication) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public Page<Tutor> search(final TutorSearchCriteria criteria) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public Tutor getPublishedById(final long tutorId) {
            if (published == null) {
                throw new TutorNotFoundException(tutorId);
            }
            return published;
        }

        @Override
        public Tutor updateProfile(final long tutorId, final TutorPublication publication) {
            this.updateProfileCalled = true;
            this.updateProfileCalledWith = publication;
            return published;
        }
    }

    @Mock
    private TutorDetailView tutorDetailView;

    @Mock
    private LanguageNameMatcher languageNameMatcher;

    @Mock
    private NeighborhoodService neighborhoodService;

    @Mock
    private RoleService roleService;

    @Mock
    private UserService userService;

    // A plain Mockito.mock(), not @Mock: this field initializer runs before
    // MockitoExtension injects @Mock fields, and it feeds the constructor
    // call right below in the same initializer chain.
    private final MyClassesView myClassesView = org.mockito.Mockito.mock(MyClassesView.class);

    private final FakeTutorService tutorService = new FakeTutorService();
    private final TutorController controller =
            new TutorController(tutorService, tutorDetailView, languageNameMatcher, neighborhoodService,
                    roleService, userService, new SessionPrincipalRefresher(), myClassesView);

    private static Tutor tutor() {
        return Tutor.builder(TUTOR_ID).user(CURRENT_USER).presentation("Clases.")
                .modalities(EnumSet.of(Modality.VIRTUAL)).build();
    }

    private BindingResult noErrors(final Object form, final String name) {
        return new BeanPropertyBindingResult(form, name);
    }

    @Test
    void editTutorProfilePrefillsTheFormFromThePublishedTutor() {
        tutorService.published = tutor();

        final ModelAndView mav = controller.editTutorProfile(CURRENT_USER);

        assertEquals("tutor-edit", mav.getViewName());
        final TutorProfileForm form = (TutorProfileForm) mav.getModel().get("tutorProfileForm");
        assertEquals("Clases.", form.getPresentation());
        // tutor-edit.jsp needs the raw Tutor too (e.g. its existing photo id,
        // which profilePhoto -- an upload-only MultipartFile -- never carries).
        assertEquals(tutorService.published, mav.getModel().get("tutor"));
    }

    @Test
    void updateTutorProfileCallsTheServiceAndRedirectsToTheTutorPage() {
        tutorService.published = tutor();
        final TutorProfileForm form = TutorProfileForm.of(tutor());
        form.setPresentation("Presentacion nueva.");
        form.setHourlyRate(new BigDecimal("8000"));

        final ModelAndView mav = controller.updateTutorProfile(
                form, noErrors(form, "tutorProfileForm"), CURRENT_USER);

        assertTrue(tutorService.updateProfileCalled);
        assertEquals("Presentacion nueva.", tutorService.updateProfileCalledWith.getPresentation());
        assertEquals("redirect:/tutors/" + TUTOR_ID, mav.getViewName());
    }

    @Test
    void updateTutorProfileWithBindingErrorsReturnsToTheEditViewWithoutCallingTheService() {
        tutorService.published = tutor();
        final TutorProfileForm form = TutorProfileForm.of(tutor());
        final BindingResult errors = noErrors(form, "tutorProfileForm");
        errors.rejectValue("presentation", "NotBlank");

        final ModelAndView mav = controller.updateTutorProfile(form, errors, CURRENT_USER);

        assertFalse(tutorService.updateProfileCalled);
        assertEquals("tutor-edit", mav.getViewName());
        // tutor-edit.jsp reads tutor.profileImageId to show the existing
        // photo; missing it here would silently drop it on a failed submit.
        assertEquals(tutorService.published, mav.getModel().get("tutor"));
    }
}
