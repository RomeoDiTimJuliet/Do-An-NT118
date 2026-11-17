package com.doan.studyy.features.auth.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.doan.studyy.R;

import org.junit.Test;

public class LinkedAccountsViewModelTest {

    @Test
    public void validPhoneAndCodePass() {
        assertNull(LinkedAccountsViewModel.phoneError("0938777001", "123456"));
    }

    @Test
    public void surroundingSpacesAreIgnored() {
        assertNull(LinkedAccountsViewModel.phoneError(" 0938777001 ", " 123456 "));
    }

    @Test
    public void badPhoneIsRejectedBeforeCode() {
        Integer expected = R.string.msg_auth_linked_phone_invalid;
        assertEquals(expected, LinkedAccountsViewModel.phoneError("0123456789", "123456"));
        assertEquals(expected, LinkedAccountsViewModel.phoneError("093877700", "123456"));
        assertEquals(expected, LinkedAccountsViewModel.phoneError(null, "123456"));
    }

    @Test
    public void badCodeIsRejected() {
        Integer expected = R.string.msg_auth_linked_code_invalid;
        assertEquals(expected, LinkedAccountsViewModel.phoneError("0938777001", "12345"));
        assertEquals(expected, LinkedAccountsViewModel.phoneError("0938777001", "12345a"));
        assertEquals(expected, LinkedAccountsViewModel.phoneError("0938777001", null));
    }
}
