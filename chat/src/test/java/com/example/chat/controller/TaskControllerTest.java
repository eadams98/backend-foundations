package com.example.chat.controller;

import com.example.chat.dto.TaskDTO;
import com.example.chat.service.TaskService;
import com.example.chat.security.service.impl.JwtServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.mockito.BDDMockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;


@WebMvcTest(TaskController.class)
@AutoConfigureMockMvc(addFilters = false)
@Slf4j
public class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskServiceImpl;

    @MockitoBean
    private JwtServiceImpl jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    private ObjectMapper objectMapper = new ObjectMapper();

    @Test
    public void findTaskById() throws Exception {
        log.info("findTaskById test start");
        TaskDTO taskDTO = new TaskDTO();
        taskDTO.setId(1);
        taskDTO.setTitle("title");
        BDDMockito.given(taskServiceImpl.findTaskById(BDDMockito.anyInt()))
                .willReturn(taskDTO);


        mockMvc.perform(MockMvcRequestBuilders.get("/tasks/1"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.id").value(Integer.valueOf(1)))
                .andExpect(MockMvcResultMatchers.jsonPath("$.title").value("title"));
    }

    @Test
    public void createTask() throws Exception {
        log.info("createTask test start");

        TaskDTO requestTaskDTO = new TaskDTO();
        requestTaskDTO.setId(null);
        requestTaskDTO.setTitle("title");

        TaskDTO responseTaskDTO = new TaskDTO();
        responseTaskDTO.setId(1);
        responseTaskDTO.setTitle("title");

        BDDMockito.given(taskServiceImpl.createTask(BDDMockito.any()))
                .willReturn(responseTaskDTO);

        mockMvc.perform(MockMvcRequestBuilders.post("/tasks").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(requestTaskDTO)))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.id").value(Integer.valueOf(1)))
                .andExpect(MockMvcResultMatchers.jsonPath("$.title").value("title"));
    }

    @Test
    public void createTaskButFailingValidation() throws Exception {
        log.info("createTask test start");

        TaskDTO requestTaskDTO = new TaskDTO();
        requestTaskDTO.setId(null);
        requestTaskDTO.setTitle(null);

        mockMvc.perform(MockMvcRequestBuilders.post("/tasks").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(requestTaskDTO)))
                .andExpect(MockMvcResultMatchers.status().isBadRequest())
                .andExpect(MockMvcResultMatchers.jsonPath("$.error").value("Validation failed"));
                //.andExpect(MockMvcResultMatchers.jsonPath("$.title").value("title"));
    }

}
