package service;

import domain.CererePrietenie;
import domain.Prietenie;
import domain.StatusCerere;
import domain.Utilizator;
import domain.validators.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import repository.Repository;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link CererePrietenieService} using Mockito repository mocks (without database access).
 */
@ExtendWith(MockitoExtension.class)
class CererePrietenieServiceTest {

    @Mock
    private Repository<Long, Utilizator> userRepository;

    @Mock
    private Repository<Long, Prietenie> friendshipRepository;

    @Mock
    private Repository<Long, CererePrietenie> requestRepository;

    private CererePrietenieService requestService;

    private Utilizator user1;
    private Utilizator user2;

    @BeforeEach
    void setUp() {
        PrietenieService friendshipService = new PrietenieService(userRepository, friendshipRepository);
        requestService = new CererePrietenieService(userRepository, requestRepository, friendshipService);

        user1 = new Utilizator("Ana", "Pop");
        user1.setId(1L);

        user2 = new Utilizator("Ion", "Ionescu");
        user2.setId(2L);
    }

    @Test
    void sendRequest_toSelf_throwsValidationException() {
        assertThrows(ValidationException.class, () -> requestService.sendRequest(1L, 1L));

        verify(requestRepository, never()).save(any());
    }

    @Test
    void sendRequest_duplicatePendingBetweenSameUsers_throwsValidationException() {
        when(userRepository.findOne(1L)).thenReturn(user1);
        when(userRepository.findOne(2L)).thenReturn(user2);

        CererePrietenie existingPending = new CererePrietenie(user1, user2, StatusCerere.PENDING, LocalDateTime.now());
        existingPending.setId(10L);
        when(requestRepository.findAll()).thenReturn(List.of(existingPending));

        assertThrows(ValidationException.class, () -> requestService.sendRequest(1L, 2L));

        verify(requestRepository, never()).save(any());
    }

    @Test
    void respondToRequest_approve_setsStatusApprovedAndSavesFriendship() {
        CererePrietenie pendingRequest = new CererePrietenie(user1, user2, StatusCerere.PENDING, LocalDateTime.now());
        pendingRequest.setId(10L);

        when(requestRepository.findOne(10L)).thenReturn(pendingRequest);
        when(userRepository.findOne(1L)).thenReturn(user1);
        when(userRepository.findOne(2L)).thenReturn(user2);

        requestService.respondToRequest(10L, 2L, true);

        assertEquals(StatusCerere.APPROVED, pendingRequest.getStatus());
        verify(requestRepository).update(pendingRequest);
        verify(friendshipRepository).save(any(Prietenie.class));
    }

    @Test
    void respondToRequest_reject_setsStatusRejectedAndDoesNotSaveFriendship() {
        CererePrietenie pendingRequest = new CererePrietenie(user1, user2, StatusCerere.PENDING, LocalDateTime.now());
        pendingRequest.setId(10L);

        when(requestRepository.findOne(10L)).thenReturn(pendingRequest);

        requestService.respondToRequest(10L, 2L, false);

        assertEquals(StatusCerere.REJECTED, pendingRequest.getStatus());
        verify(requestRepository).update(pendingRequest);
        verify(friendshipRepository, never()).save(any());
    }

    @Test
    void sendRequest_validUsers_savesPendingRequest() {
        when(userRepository.findOne(1L)).thenReturn(user1);
        when(userRepository.findOne(2L)).thenReturn(user2);
        when(requestRepository.findAll()).thenReturn(List.of());

        CererePrietenie created = requestService.sendRequest(1L, 2L);

        assertEquals(StatusCerere.PENDING, created.getStatus());
        assertEquals(user1, created.getFrom());
        assertEquals(user2, created.getTo());
        verify(requestRepository).save(any(CererePrietenie.class));
    }
}