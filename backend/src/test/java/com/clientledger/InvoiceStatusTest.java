package com.clientledger;

import com.clientledger.domain.InvoiceStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InvoiceStatusTest {

    @Test
    void enforcesStrictDraftSentPaidStateMachine() {
        assertThat(InvoiceStatus.DRAFT.canTransitionTo(InvoiceStatus.SENT)).isTrue();
        assertThat(InvoiceStatus.DRAFT.canTransitionTo(InvoiceStatus.PAID)).isFalse();
        assertThat(InvoiceStatus.DRAFT.canTransitionTo(InvoiceStatus.DRAFT)).isFalse();

        assertThat(InvoiceStatus.SENT.canTransitionTo(InvoiceStatus.PAID)).isTrue();
        assertThat(InvoiceStatus.SENT.canTransitionTo(InvoiceStatus.DRAFT)).isFalse();

        assertThat(InvoiceStatus.PAID.canTransitionTo(InvoiceStatus.SENT)).isFalse();
        assertThat(InvoiceStatus.PAID.canTransitionTo(InvoiceStatus.DRAFT)).isFalse();
    }
}
