package com.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.entity.Book;
import com.library.entity.Reservation;
import com.library.entity.User;
import com.library.exception.BusinessException;
import com.library.mapper.BookMapper;
import com.library.mapper.ReservationMapper;
import com.library.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationMapper reservationMapper;
    @Mock
    private BookMapper bookMapper;
    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private ReservationService reservationService;

    private User activeUser;
    private User disabledUser;
    private Book book;

    @BeforeEach
    void setUp() {
        activeUser = new User();
        activeUser.setId(1L);
        activeUser.setUsername("testuser");
        activeUser.setStatus(1);

        disabledUser = new User();
        disabledUser.setId(2L);
        disabledUser.setUsername("disabled");
        disabledUser.setStatus(0);

        book = new Book();
        book.setId(10L);
        book.setTitle("Test Book");
        book.setAvailableStock(0);
    }

    private Reservation makeReservation(Long id, Long userId, Long bookId, String status, int queuePosition) {
        Reservation r = new Reservation();
        r.setId(id);
        r.setUserId(userId);
        r.setBookId(bookId);
        r.setStatus(status);
        r.setQueuePosition(queuePosition);
        return r;
    }

    @Nested
    class ReserveTests {

        @Test
        void success() {
            when(userMapper.selectById(1L)).thenReturn(activeUser);
            when(bookMapper.selectById(10L)).thenReturn(book);
            when(reservationMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
            when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());
            when(reservationMapper.insert(any(Reservation.class))).thenReturn(1);

            assertDoesNotThrow(() -> reservationService.reserve(1L, 10L));
            verify(reservationMapper).insert(any(Reservation.class));
        }

        @Test
        void userNotFound_throws() {
            when(userMapper.selectById(99L)).thenReturn(null);
            assertThrows(BusinessException.class, () -> reservationService.reserve(99L, 10L));
        }

        @Test
        void userDisabled_throws() {
            when(userMapper.selectById(2L)).thenReturn(disabledUser);
            assertThrows(BusinessException.class, () -> reservationService.reserve(2L, 10L));
        }

        @Test
        void bookNotFound_throws() {
            when(userMapper.selectById(1L)).thenReturn(activeUser);
            when(bookMapper.selectById(99L)).thenReturn(null);
            assertThrows(BusinessException.class, () -> reservationService.reserve(1L, 99L));
        }

        @Test
        void duplicate_throws() {
            when(userMapper.selectById(1L)).thenReturn(activeUser);
            when(bookMapper.selectById(10L)).thenReturn(book);
            when(reservationMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);
            assertThrows(BusinessException.class, () -> reservationService.reserve(1L, 10L));
        }

        @Test
        void firstInQueue_getsPosition1() {
            when(userMapper.selectById(1L)).thenReturn(activeUser);
            when(bookMapper.selectById(10L)).thenReturn(book);
            when(reservationMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
            when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());
            when(reservationMapper.insert(any(Reservation.class))).thenReturn(1);

            reservationService.reserve(1L, 10L);
            verify(reservationMapper).insert(argThat(r -> r.getQueuePosition() == 1));
        }

        @Test
        void secondInQueue_getsPosition2() {
            Reservation existing = makeReservation(1L, 2L, 10L, "WAITING", 1);

            when(userMapper.selectById(3L)).thenReturn(activeUser);
            when(bookMapper.selectById(10L)).thenReturn(book);
            when(reservationMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
            when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(existing));
            when(reservationMapper.insert(any(Reservation.class))).thenReturn(1);

            reservationService.reserve(3L, 10L);
            verify(reservationMapper).insert(argThat(r -> r.getQueuePosition() == 2));
        }
    }

    @Nested
    class CancelBasicTests {

        @Test
        void success() {
            Reservation r = makeReservation(1L, 1L, 10L, "WAITING", 1);
            when(reservationMapper.selectById(1L)).thenReturn(r);
            when(reservationMapper.updateById(any(Reservation.class))).thenReturn(1);
            when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

            assertDoesNotThrow(() -> reservationService.cancel(1L));
            verify(reservationMapper).updateById(argThat(x -> "CANCELLED".equals(x.getStatus())));
        }

        @Test
        void notFound_throws() {
            when(reservationMapper.selectById(99L)).thenReturn(null);
            assertThrows(BusinessException.class, () -> reservationService.cancel(99L));
        }

        @Test
        void alreadyFulfilled_throws() {
            when(reservationMapper.selectById(1L)).thenReturn(makeReservation(1L, 1L, 10L, "FULFILLED", 1));
            assertThrows(BusinessException.class, () -> reservationService.cancel(1L));
        }

        @Test
        void alreadyCancelled_throws() {
            when(reservationMapper.selectById(1L)).thenReturn(makeReservation(1L, 1L, 10L, "CANCELLED", 1));
            assertThrows(BusinessException.class, () -> reservationService.cancel(1L));
        }

        @Test
        void notifiedReservation_succeeds() {
            Reservation r = makeReservation(1L, 1L, 10L, "NOTIFIED", 1);
            when(reservationMapper.selectById(1L)).thenReturn(r);
            when(reservationMapper.updateById(any(Reservation.class))).thenReturn(1);
            when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

            assertDoesNotThrow(() -> reservationService.cancel(1L));
            verify(reservationMapper).updateById(argThat(x -> "CANCELLED".equals(x.getStatus())));
        }
    }

    @Nested
    class RebuildQueuePositionTests {

        @Test
        void directRebuild_emptyList_noUpdates() {
            when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

            reservationService.rebuildQueuePositions(10L);

            verify(reservationMapper, never()).updateById(any(Reservation.class));
        }

        @Test
        void directRebuild_positionsAlreadyCorrect_noUpdates() {
            Reservation r1 = makeReservation(1L, 1L, 10L, "WAITING", 1);
            Reservation r2 = makeReservation(2L, 2L, 10L, "WAITING", 2);
            when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(r1, r2));

            reservationService.rebuildQueuePositions(10L);

            verify(reservationMapper, never()).updateById(any(Reservation.class));
        }

        @Test
        void directRebuild_gapInPositions_renumbersSequentially() {
            Reservation r2 = makeReservation(2L, 2L, 10L, "WAITING", 3);
            Reservation r3 = makeReservation(3L, 3L, 10L, "WAITING", 5);
            when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(r2, r3));
            when(reservationMapper.updateById(any(Reservation.class))).thenReturn(1);

            reservationService.rebuildQueuePositions(10L);

            assertEquals(1, r2.getQueuePosition());
            assertEquals(2, r3.getQueuePosition());
            verify(reservationMapper, times(2)).updateById(any(Reservation.class));
        }

        @Test
        void cancelOnlyOne_noRebuild() {
            Reservation cancelled = makeReservation(1L, 1L, 10L, "WAITING", 1);
            when(reservationMapper.selectById(1L)).thenReturn(cancelled);
            when(reservationMapper.updateById(any(Reservation.class))).thenReturn(1);
            when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

            reservationService.cancel(1L);

            verify(reservationMapper, times(1)).updateById(any(Reservation.class));
        }

        @Test
        void cancelPos1_twoRemaining_shiftBothForward() {
            Reservation cancelled = makeReservation(1L, 1L, 10L, "WAITING", 1);
            Reservation r2 = makeReservation(2L, 2L, 10L, "WAITING", 2);
            Reservation r3 = makeReservation(3L, 3L, 10L, "WAITING", 3);

            when(reservationMapper.selectById(1L)).thenReturn(cancelled);
            when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(r2, r3));

            List<Reservation> rebuildUpdates = new ArrayList<>();
            when(reservationMapper.updateById(any(Reservation.class))).thenAnswer(inv -> {
                Reservation arg = inv.getArgument(0);
                if (!"CANCELLED".equals(arg.getStatus())) rebuildUpdates.add(arg);
                return 1;
            });

            reservationService.cancel(1L);

            assertEquals(1, r2.getQueuePosition());
            assertEquals(2, r3.getQueuePosition());
            assertEquals(2, rebuildUpdates.size());
            assertEquals(1, rebuildUpdates.get(0).getQueuePosition());
            assertEquals(2, rebuildUpdates.get(1).getQueuePosition());
        }

        @Test
        void cancelPos2_pos1Unchanged_pos3Becomes2() {
            Reservation r1 = makeReservation(1L, 1L, 10L, "WAITING", 1);
            Reservation cancelled = makeReservation(2L, 2L, 10L, "WAITING", 2);
            Reservation r3 = makeReservation(3L, 3L, 10L, "WAITING", 3);

            when(reservationMapper.selectById(2L)).thenReturn(cancelled);
            when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(r1, r3));
            when(reservationMapper.updateById(any(Reservation.class))).thenReturn(1);

            reservationService.cancel(2L);

            assertEquals(1, r1.getQueuePosition());
            assertEquals(2, r3.getQueuePosition());
        }

        @Test
        void cancelMiddleOf5_onlyLaterPositionsShift() {
            Reservation r1 = makeReservation(1L, 1L, 10L, "WAITING", 1);
            Reservation r2 = makeReservation(2L, 2L, 10L, "WAITING", 2);
            Reservation cancelled = makeReservation(3L, 3L, 10L, "WAITING", 3);
            Reservation r4 = makeReservation(4L, 4L, 10L, "WAITING", 4);
            Reservation r5 = makeReservation(5L, 5L, 10L, "WAITING", 5);

            when(reservationMapper.selectById(3L)).thenReturn(cancelled);
            when(reservationMapper.selectList(any(LambdaQueryWrapper.class)))
                    .thenReturn(List.of(r1, r2, r4, r5));
            when(reservationMapper.updateById(any(Reservation.class))).thenReturn(1);

            reservationService.cancel(3L);

            assertEquals(1, r1.getQueuePosition());
            assertEquals(2, r2.getQueuePosition());
            assertEquals(3, r4.getQueuePosition());
            assertEquals(4, r5.getQueuePosition());
        }

        @Test
        void cancelNotifiedUser_notifiedAndWaitingBothRebuild() {
            Reservation cancelled = makeReservation(1L, 1L, 10L, "WAITING", 1);
            Reservation notified = makeReservation(2L, 2L, 10L, "NOTIFIED", 2);
            Reservation r3 = makeReservation(3L, 3L, 10L, "WAITING", 3);

            when(reservationMapper.selectById(1L)).thenReturn(cancelled);
            when(reservationMapper.selectList(any(LambdaQueryWrapper.class)))
                    .thenReturn(List.of(notified, r3));
            when(reservationMapper.updateById(any(Reservation.class))).thenReturn(1);

            reservationService.cancel(1L);

            assertEquals(1, notified.getQueuePosition());
            assertEquals(2, r3.getQueuePosition());
            assertEquals("NOTIFIED", notified.getStatus());
        }

        @Test
        void fulfillPos1_remainingShiftUp() {
            Reservation fulfilled = makeReservation(1L, 1L, 10L, "NOTIFIED", 1);
            Reservation r2 = makeReservation(2L, 2L, 10L, "WAITING", 2);
            Reservation r3 = makeReservation(3L, 3L, 10L, "WAITING", 3);

            when(reservationMapper.selectById(1L)).thenReturn(fulfilled);
            when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(r2, r3));
            when(reservationMapper.updateById(any(Reservation.class))).thenReturn(1);

            reservationService.fulfill(1L);

            assertEquals(1, r2.getQueuePosition());
            assertEquals(2, r3.getQueuePosition());
        }

        @Test
        void fulfillOnlyOne_noRebuild() {
            Reservation fulfilled = makeReservation(1L, 1L, 10L, "NOTIFIED", 1);
            when(reservationMapper.selectById(1L)).thenReturn(fulfilled);
            when(reservationMapper.updateById(any(Reservation.class))).thenReturn(1);
            when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

            reservationService.fulfill(1L);

            verify(reservationMapper, times(1)).updateById(any(Reservation.class));
        }
    }

    @Nested
    class NotifyTests {

        @Test
        void noWaiting_returnsNull() {
            when(reservationMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
            assertNull(reservationService.notifyNextInQueue(10L));
        }

        @Test
        void hasWaiting_setsNotified() {
            Reservation next = makeReservation(1L, 1L, 10L, "WAITING", 1);
            when(reservationMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(next);
            when(reservationMapper.updateById(any(Reservation.class))).thenReturn(1);

            Reservation result = reservationService.notifyNextInQueue(10L);

            assertNotNull(result);
            assertEquals("NOTIFIED", result.getStatus());
            assertNotNull(result.getNotifiedAt());
        }
    }

    @Nested
    class FulfillTests {

        @Test
        void success() {
            Reservation r = makeReservation(1L, 1L, 10L, "NOTIFIED", 1);
            when(reservationMapper.selectById(1L)).thenReturn(r);
            when(reservationMapper.updateById(any(Reservation.class))).thenReturn(1);
            when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

            assertDoesNotThrow(() -> reservationService.fulfill(1L));
            verify(reservationMapper).updateById(argThat(x -> "FULFILLED".equals(x.getStatus())));
        }

        @Test
        void notNotified_throws() {
            when(reservationMapper.selectById(1L)).thenReturn(makeReservation(1L, 1L, 10L, "WAITING", 1));
            assertThrows(BusinessException.class, () -> reservationService.fulfill(1L));
        }

        @Test
        void notFound_throws() {
            when(reservationMapper.selectById(99L)).thenReturn(null);
            assertThrows(BusinessException.class, () -> reservationService.fulfill(99L));
        }
    }

    @Test
    void countWaiting_returnsCorrectCount() {
        when(reservationMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(3L);
        assertEquals(3L, reservationService.countWaiting(10L));
    }

    @Test
    void getById_delegates() {
        Reservation r = makeReservation(5L, 1L, 10L, "WAITING", 2);
        when(reservationMapper.selectById(5L)).thenReturn(r);
        assertEquals(r, reservationService.getById(5L));
    }
}
