package com.bmsce.restaurantreservation.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.bmsce.restaurantreservation.controller.CustomerController;
import com.bmsce.restaurantreservation.service.CustomerService;

class GlobalExceptionHandlerTests {

    private static final String INTERNAL_DETAIL = "internal database details";

    @Test
    void unexpectedFailuresAreServerErrorsAndHideInternalDetails() throws Exception {
        assertSafeError(new IllegalStateException(INTERNAL_DETAIL), HttpStatus.INTERNAL_SERVER_ERROR);
        assertSafeError(new IllegalArgumentException(INTERNAL_DETAIL), HttpStatus.INTERNAL_SERVER_ERROR);
        assertSafeError(new RuntimeException(INTERNAL_DETAIL), HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    void databaseConstraintFailuresHideInternalDetails() throws Exception {
        assertSafeError(new DataIntegrityViolationException(INTERNAL_DETAIL), HttpStatus.CONFLICT);
    }

    private void assertSafeError(RuntimeException failure, HttpStatus expected) throws Exception {
        CustomerService service = mock(CustomerService.class);
        when(service.getAllCustomers()).thenThrow(failure);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new CustomerController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();

        mvc.perform(get("/api/customers"))
                .andExpect(status().is(expected.value()))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(expected.value()))
                .andExpect(jsonPath("$.error").value(expected.getReasonPhrase()))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/customers"))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.exception").doesNotExist())
                .andExpect(content().string(not(containsString(INTERNAL_DETAIL))))
                .andExpect(content().string(not(containsString(failure.getClass().getName()))));
    }
}
