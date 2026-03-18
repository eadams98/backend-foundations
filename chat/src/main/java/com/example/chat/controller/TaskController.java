package com.example.chat.controller;

import com.example.chat.dto.PageResponse;
import com.example.chat.dto.TaskDTO;
import com.example.chat.service.TaskService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Slf4j
@RequestMapping("/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<TaskDTO>> getTasksByTitleContainingIgnoreCase(@RequestParam(required = false) String title, Pageable pageable) {
        PageResponse<TaskDTO> pageTasks = taskService.getTasksByTitle(title, pageable);
        return ResponseEntity.ok(pageTasks);
    }

    /*
    @GetMapping
    public ResponseEntity<PageResponse<TaskDTO>> getTasks(Pageable pageable) {
        PageResponse<TaskDTO> pageTasks = taskService.getTasks(pageable);
        return ResponseEntity.ok(pageTasks);
    }*/

    @GetMapping("/{id}")
    public ResponseEntity<TaskDTO> getTask(@PathVariable Integer id) {
        TaskDTO taskDTO = taskService.findTaskById(id);
        return ResponseEntity.ok(taskDTO);
    }

    @PostMapping
    public ResponseEntity<TaskDTO> createTask(@RequestBody @Valid TaskDTO taskDTO) {
        TaskDTO createdTaskDTO = taskService.createTask(taskDTO);
        return ResponseEntity.ok(createdTaskDTO);
    }

    @GetMapping("/admin/test")
    public ResponseEntity<String> test() {
        return ResponseEntity.ok("test");
    }

}
