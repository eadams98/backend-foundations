package com.example.chat.service.impl;

import com.example.chat.dto.PageResponse;
import com.example.chat.dto.TaskDTO;
import com.example.chat.entity.Task;
import com.example.chat.repository.TaskRepository;
import com.example.chat.service.TaskService;
import io.micrometer.common.util.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;

    public TaskServiceImpl(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Override
    public PageResponse<TaskDTO> getTasksByTitle(String title, Pageable pageable) {
        Page<Task> entityPage = new PageImpl<Task>(new ArrayList<>());
        if (StringUtils.isBlank(title)) {
            entityPage = taskRepository.findAll(pageable);
        }
        else {
            entityPage = taskRepository.findByTitleContaining(title, pageable);
        }

        log.info("total elements: {}", entityPage.getTotalElements());

        List<TaskDTO> taskDTOs = entityPage.get()
                .map(this::convertTaskEntitytoDTO)
                .toList();

        PageResponse<TaskDTO> dtoPage = new PageResponse<>(taskDTOs, pageable.getPageNumber(), pageable.getPageSize(),taskDTOs.size(),entityPage.getTotalPages(), entityPage.isFirst(), entityPage.isLast());
        log.info("page {} and entity {}", pageable, entityPage);
        return dtoPage;
    }

    @Override
    public PageResponse<TaskDTO> getTasks(Pageable pageable) {
        Page<Task> entityPage = taskRepository.findAll(pageable);
        List<TaskDTO> taskDTOs = entityPage.get()
                .map(this::convertTaskEntitytoDTO)
                .toList();
        //Page<TaskDTO> dtoPage = new PageImpl<>(taskDTOs, pageable, taskDTOs.size());
        PageResponse<TaskDTO> dtoPage = new PageResponse<>(taskDTOs, pageable.getPageNumber(), pageable.getPageSize(),taskDTOs.size(),entityPage.getTotalPages(), entityPage.isFirst(), entityPage.isLast());
        log.info("page {} and entity {}", pageable, entityPage);
        return dtoPage;
    }

    @Override
    @Cacheable(value = "tasksCache")
    public TaskDTO findTaskById(Integer id) {
        Optional<Task> taskOpt = taskRepository.findById(id);
        TaskDTO taskDTO = new TaskDTO();

        if (taskOpt.isPresent()) {
            Task task = taskOpt.get();
            taskDTO.setId(task.getId());
            taskDTO.setTitle(task.getTitle());
        }
        return taskDTO;
    }

    @Override
    @CachePut(value = "tasksCache", key = "#result.id")
    public TaskDTO createTask(TaskDTO taskDTO) {
        Task task = new Task();
        task.setTitle(taskDTO.getTitle());
        task = taskRepository.save(task);
        taskDTO.setId(task.getId());
        return taskDTO;
    }

    private TaskDTO convertTaskEntitytoDTO(Task task) {
        TaskDTO taskDTO =  new TaskDTO();
        if (task == null)
            return taskDTO;
        taskDTO.setId(task.getId());
        taskDTO.setTitle(task.getTitle());
        return taskDTO;
    }
}
