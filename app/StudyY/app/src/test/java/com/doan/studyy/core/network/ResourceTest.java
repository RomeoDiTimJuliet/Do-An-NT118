package com.doan.studyy.core.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ResourceTest {

    @Test
    public void loadingHasNoDataAndNoError() {
        Resource<String> resource = Resource.loading();

        assertTrue(resource.isLoading());
        assertFalse(resource.isSuccess());
        assertFalse(resource.isError());
        assertNull(resource.getData());
        assertNull(resource.getError());
        assertNull(resource.getErrorMessage());
    }

    @Test
    public void loadingIsSharedBecauseItCarriesNoState() {
        assertSame(Resource.loading(), Resource.loading());
    }
    @Test
    public void successCarriesData() {
        Resource<String> resource = Resource.success("hello");

        assertEquals(Resource.Status.SUCCESS, resource.getStatus());
        assertTrue(resource.isSuccess());
        assertFalse(resource.isLoading());
        assertFalse(resource.isError());
        assertEquals("hello", resource.getData());
        assertNull(resource.getError());
    }

    @Test
    public void successMayCarryNullForVoidEndpoints() {
        Resource<Void> resource = Resource.success(null);

        assertTrue(resource.isSuccess());
        assertNull(resource.getData());
    }

    @Test
    public void errorCarriesExceptionAndHidesData() {
        ApiException exception = new ApiException(
                ApiException.Kind.VALIDATION,
                400,
                "Mật khẩu xác nhận không khớp"
        );
        Resource<String> resource = Resource.error(exception);

        assertEquals(Resource.Status.ERROR, resource.getStatus());
        assertTrue(resource.isError());
        assertFalse(resource.isLoading());
        assertFalse(resource.isSuccess());
        assertNull(resource.getData());
        assertSame(exception, resource.getError());
        assertEquals("Mật khẩu xác nhận không khớp", resource.getErrorMessage());
    }

    @Test
    public void errorMessageIsNeverEmpty() {
        ApiException exception = new ApiException(ApiException.Kind.NETWORK, 0, null);
        Resource<String> resource = Resource.error(exception);

        assertTrue(resource.getErrorMessage() != null && !resource.getErrorMessage().isEmpty());
    }
}
