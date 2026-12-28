package com.medicare.hospital.controller;

import com.medicare.hospital.dto.DepartmentDtos;
import com.medicare.hospital.service.DepartmentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping
    public List<DepartmentDtos.DepartmentResponse> listActiveDepartments() {
        return departmentService.listActiveDepartments();
    }
}
