package com.procureflow.identity.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.procureflow.identity.entity.Department;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

}
