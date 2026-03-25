package com.prototype.importservice.api;

import com.prototype.importservice.domain.InputFile;
import com.prototype.importservice.domain.InputFileRepository;
import com.prototype.importservice.service.FileDiscoveryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class FilesControllerContractTest {

    @Autowired MockMvc mockMvc;
    @MockBean InputFileRepository inputFileRepository;
    @MockBean FileDiscoveryService fileDiscoveryService;

    @Test
    void listFiles_returns200WithArray() throws Exception {
        when(fileDiscoveryService.discoverAndRegisterFiles()).thenReturn(List.of());
        when(inputFileRepository.findAll()).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/files"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void getFileDetails_returns404WhenNotFound() throws Exception {
        UUID id = UUID.randomUUID();
        when(inputFileRepository.findById(id)).thenReturn(Optional.empty());
        mockMvc.perform(get("/api/v1/files/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    void getFileDetails_returns200WithPayments() throws Exception {
        UUID id = UUID.randomUUID();
        InputFile file = new InputFile();
        file.getClass().getDeclaredFields(); // just to reference
        // Use reflection to set id for test
        var idField = InputFile.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(file, id);
        file.setFileName("test.csv");
        file.setDirectoryPath("/data/input/bankpl");
        file.setFormatType("BANKPL");
        file.setImportStatus("COMPLETED");

        when(inputFileRepository.findById(id)).thenReturn(Optional.of(file));
        when(fileDiscoveryService.discoverAndRegisterFiles()).thenReturn(List.of());
        // paymentRepository is loaded from context, will return empty list
        mockMvc.perform(get("/api/v1/files/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.fileName").value("test.csv"))
                .andExpect(jsonPath("$.payments").isArray());
    }
}
