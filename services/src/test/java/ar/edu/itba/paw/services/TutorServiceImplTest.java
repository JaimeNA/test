package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TimeSlot;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorPublication;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.persistence.TutorDao;
import ar.edu.itba.paw.services.exceptions.EmailAlreadyRegisteredException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TutorServiceImplTest {

    private static final long USER_ID = 42L;
    private static final String EMAIL = "ana@mail.com";
    private static final String NAME = "Ana Pérez";

    @Mock
    private TutorDao tutorDao;

    @Mock
    private UserService userService;

    @Mock
    private ImageService imageService;

    @InjectMocks
    private TutorServiceImpl tutorService;

    private static TutorPublication publication() {
        return TutorPublication.builder()
                .name(NAME)
                .email(EMAIL)
                .presentation("Clases de conversación.")
                .modality(Modality.VIRTUAL)
                .hourlyRate(new BigDecimal("7000"))
                .languages(Collections.singletonList(
                        new LanguageOffer(Language.EN, ProficiencyLevel.B1, ProficiencyLevel.C1)))
                .availability(Arrays.asList(
                        new TimeSlot((short) 0, (short) 16),
                        new TimeSlot((short) 0, (short) 17)))
                .build();
    }

    private static User user() {
        return new User(USER_ID, EMAIL, null, NAME, null, "es", OffsetDateTime.now());
    }

    @Test
    void publishDevuelveElPerfilCreadoParaElUsuarioNuevo() {
        final Tutor created = Tutor.builder(USER_ID).published(true).build();
        when(userService.create(EMAIL, NAME, "es")).thenReturn(user());
        when(tutorDao.createProfile(anyLong(), any(), any(), anyBoolean(), anyShort(), any(), any(), any()))
                .thenReturn(created);

        final Tutor published = tutorService.publish(publication());

        assertEquals(created, published);
        assertEquals(USER_ID, published.getId());
    }

    @Test
    void publishFallaSiElEmailYaEstaRegistrado() {
        when(userService.create(EMAIL, NAME, "es")).thenThrow(new EmailAlreadyRegisteredException(EMAIL));

        final EmailAlreadyRegisteredException thrown =
                assertThrows(EmailAlreadyRegisteredException.class, () -> tutorService.publish(publication()));

        assertEquals(EMAIL, thrown.getEmail());
    }
}
