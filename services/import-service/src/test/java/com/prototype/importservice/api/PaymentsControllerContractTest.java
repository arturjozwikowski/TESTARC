package com.prototype.importservice.api;

import com.prototype.importservice.domain.ImportedPaymentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentsControllerContractTest {

    @Autowired MockMvc mockMvc;
    @MockBean ImportedPaymentRepository paymentRepository;

    @Test
    void getPayment_returns404WhenNotFound() throws Exception {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.empty());
        mockMvc.perform(get("/api/v1/payments/" + id))
                .andExpect(status().isNotFound());
    }
}
