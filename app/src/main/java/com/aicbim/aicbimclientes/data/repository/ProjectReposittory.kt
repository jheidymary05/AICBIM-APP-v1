package com.aicbim.aicbimclientes.data.repository

import com.aicbim.aicbimclientes.data.SupabaseClient
import com.aicbim.aicbimclientes.domain.model.Project
import com.aicbim.aicbimclientes.domain.repository.ProjectRepository
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ProjectRepositoryImpl : ProjectRepository {

    override suspend fun getProjects(userId: String): List<Project> {
        return try {
            withContext(Dispatchers.IO) {
                SupabaseClient.client.postgrest["projects"]
                    .select {
                        filter { eq("user_id", userId) }
                    }
                    .decodeList<Project>()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    override suspend fun createProject(project: Project): Boolean {
        return try {
            withContext(Dispatchers.IO) {
                SupabaseClient.client.postgrest["projects"].insert(project)
            }
            true
        } catch (e: Exception) {
            false
        }
    }
}