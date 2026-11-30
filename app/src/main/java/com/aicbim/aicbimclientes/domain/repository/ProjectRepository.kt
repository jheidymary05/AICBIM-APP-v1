package com.aicbim.aicbimclientes.domain.repository

import com.aicbim.aicbimclientes.domain.model.Project

interface ProjectRepository {
    suspend fun getProjects(userId: String): List<Project>
    suspend fun createProject(project: Project): Boolean
}