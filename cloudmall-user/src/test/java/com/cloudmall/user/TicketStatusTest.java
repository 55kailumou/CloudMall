package com.cloudmall.user;

import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.user.enums.TicketStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TicketStatusTest {

    @Test
    void testLegalTransitions() {
        assertDoesNotThrow(() -> TicketStatus.validateTransition(0, TicketStatus.PROCESSING));
        assertDoesNotThrow(() -> TicketStatus.validateTransition(1, TicketStatus.RESOLVED));
        assertDoesNotThrow(() -> TicketStatus.validateTransition(2, TicketStatus.CLOSED));
    }

    @Test
    void testIllegalTransitionsRejected() {
        int[][] illegalPairs = {
                {0, 2}, {0, 3}, {1, 0}, {2, 1}, {3, 0}, {3, 2}, {3, 3}
        };
        for (int[] pair : illegalPairs) {
            TicketStatus target = TicketStatus.fromCode(pair[1]);
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> TicketStatus.validateTransition(pair[0], target));
            assertEquals(ErrorCode.INVALID_TICKET_STATE.getCode(), ex.getCode());
        }

        assertThrows(BusinessException.class, () -> TicketStatus.fromCode(99));
        assertThrows(BusinessException.class, () -> TicketStatus.fromCode(null));
    }
}
