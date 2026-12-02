package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.CertificateVerification
import com.example.model.CourseCertificate
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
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
import java.util.UUID

class CertificateRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    fun observeStudentCertificates(studentId: String): Flow<List<CourseCertificate>> = flow {
        emitAll(
            db.collection("certificates")
                .whereEqualTo("studentId", studentId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CourseCertificate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.completionDateMillis }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == studentId) {
                        handleFirestoreError(toLog, OperationType.LIST, "certificates")
                    }
                    throw error
                }
        )
    }

    fun observeFacultyCertificates(facultyId: String): Flow<List<CourseCertificate>> = flow {
        emitAll(
            db.collection("certificates")
                .whereEqualTo("facultyId", facultyId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CourseCertificate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.completionDateMillis }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == facultyId) {
                        handleFirestoreError(toLog, OperationType.LIST, "certificates")
                    }
                    throw error
                }
        )
    }

    suspend fun verifyByToken(token: String): Result<CertificateVerification> {
        requireUserId()
        val cleaned = token.trim().removePrefix("atoai://verify/").trim()
        val path = "certificate_verifications/$cleaned"
        return try {
            require(cleaned.length >= 6) { "Enter a valid certificate verification token." }
            val snap = db.document(path).get().await()
            val record = snap.toObject(CertificateVerification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalArgumentException("No certificate found for token $cleaned."))
            Result.success(record)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun revokeCertificate(certificate: CourseCertificate, reason: String): Result<Unit> {
        val uid = requireUserId()
        val certPath = "certificates/${certificate.id}"
        val verPath = "certificate_verifications/${certificate.verificationToken}"
        return try {
            require(reason.trim().length >= 4) { "Provide a revocation reason (min 4 characters)." }
            val batch = db.batch()
            batch.update(
                db.document(certPath),
                mapOf(
                    "status" to "REVOKED",
                    "revocationReason" to reason.trim().take(500),
                    "revokedBy" to uid,
                    "revokedAtMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.document(verPath),
                mapOf(
                    "status" to "REVOKED",
                    "revocationReason" to reason.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val logId = "log_rev_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            batch.set(
                db.collection("audit_logs").document(logId),
                mapOf(
                    "actorId" to uid,
                    "action" to "CERTIFICATE_REVOKED",
                    "targetType" to "CERTIFICATE",
                    "targetId" to certificate.id,
                    "details" to "Revoked ${certificate.certificateNumber}: ${reason.trim().take(200)}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, certPath)
            Result.failure(e)
        }
    }
}
