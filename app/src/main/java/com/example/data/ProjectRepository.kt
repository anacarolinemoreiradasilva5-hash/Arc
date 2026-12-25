package com.example.data

import com.example.model.ArchProject
import com.example.model.MaterialPreset
import com.example.model.ProjectVersion
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ProjectRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Faça login com o Google para acessar seus projetos.")

    fun observeProjects(userId: String): Flow<List<ArchProject>> = flow {
        require(userId.isNotBlank()) { "UID inválido." }
        val path = "users/$userId/projects"
        emitAll(
            db.collection("users").document(userId).collection("projects")
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull(FirestoreMappers::snapshotToProject)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeVersions(userId: String, projectId: String): Flow<List<ProjectVersion>> = flow {
        require(userId.isNotBlank() && projectId.isNotBlank()) { "Identificador inválido." }
        val path = "users/$userId/projects/$projectId/versions"
        emitAll(
            db.collection("users").document(userId)
                .collection("projects").document(projectId)
                .collection("versions")
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull(FirestoreMappers::snapshotToVersion)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCustomMaterials(userId: String): Flow<List<MaterialPreset>> = flow {
        require(userId.isNotBlank()) { "UID inválido." }
        val path = "users/$userId/materials"
        emitAll(
            db.collection("users").document(userId).collection("materials")
                .snapshots()
                .map { snap -> snap.documents.mapNotNull(FirestoreMappers::snapshotToMaterial) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createProject(project: ArchProject): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/projects"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("projects").document()
            docPath = docRef.path
            val payload = FirestoreMappers.projectToCreatePayload(uid, project)
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProject(project: ArchProject): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/projects/${project.id}"
        return try {
            val uid = requireUserId()
            require(project.id.isNotBlank()) { "ID do projeto vazio." }
            val docRef = db.collection("users").document(uid).collection("projects").document(project.id)
            docPath = docRef.path
            val payload = FirestoreMappers.projectToUpdatePayload(project)
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveVersionSnapshot(project: ArchProject, label: String, summary: String): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/projects/${project.id}/versions"
        return try {
            val uid = requireUserId()
            require(project.id.isNotBlank()) { "Salve o projeto antes de criar uma versão." }
            val verRef = db.collection("users").document(uid)
                .collection("projects").document(project.id)
                .collection("versions").document()
            docPath = verRef.path
            val els = project.elements.take(300)
            val payload = mapOf(
                "userId" to uid,
                "projectId" to project.id,
                "label" to label.trim().ifBlank { "Versão salva" }.take(120),
                "summary" to summary.take(300),
                "elementCount" to els.size.toLong(),
                "elements" to els.map(FirestoreMappers::elementToMap),
                "rooms" to project.rooms.take(100).map(FirestoreMappers::roomToMap),
                "floors" to project.floors.take(30).map(FirestoreMappers::floorToMap),
                "createdAt" to FieldValue.serverTimestamp()
            )
            verRef.set(payload).await()
            Result.success(verRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteVersion(projectId: String, versionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/projects/$projectId/versions/$versionId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("projects").document(projectId)
                .collection("versions").document(versionId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCustomMaterial(mat: MaterialPreset): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/materials"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("materials").document()
            docPath = ref.path
            val safeHex = if (mat.colorHex.matches(Regex("^#[0-9A-Fa-f]{6,8}$"))) mat.colorHex else "#B8B4AC"
            val payload = mapOf(
                "userId" to uid,
                "name" to mat.name.trim().ifBlank { "Material" }.take(80),
                "category" to mat.category.take(40),
                "colorHex" to safeHex,
                "roughness" to mat.roughness.coerceIn(0f, 1f).toDouble(),
                "metallic" to mat.metallic.coerceIn(0f, 1f).toDouble(),
                "opacity" to mat.opacity.coerceIn(0f, 1f).toDouble(),
                "pattern" to mat.pattern.take(40),
                "favorite" to mat.favorite,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomMaterial(materialId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/materials/$materialId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("materials").document(materialId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
