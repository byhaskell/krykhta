package ua.krykhta.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import ua.krykhta.domain.DEFAULT_TYPES
import ua.krykhta.domain.LAXATIVE
import ua.krykhta.domain.TOILET
import ua.krykhta.domain.TYPES_VERSION
import ua.krykhta.domain.Family
import ua.krykhta.domain.ReminderRule
import ua.krykhta.domain.Role
import ua.krykhta.domain.generateCode
import ua.krykhta.domain.normalizeCode

class JoinException(val reason: Reason) : Exception(reason.name) {
    enum class Reason { NOT_FOUND, FULL }
}

class FamilyRepository(private val db: FirebaseFirestore) {
    private val families = db.collection("families")

    suspend fun findMyFamily(uid: String): Family? =
        families.whereArrayContains("members", uid).limit(1).get().await()
            .documents.firstOrNull()?.toFamily()

    suspend fun createFamily(uid: String, role: Role, childName: String): Family {
        val ref = families.document()
        val code = generateCode()
        val batch = db.batch()
        batch.set(
            ref,
            mapOf(
                "childName" to childName,
                "code" to code,
                "members" to listOf(uid),
                "memberRoles" to mapOf(uid to role.id),
                "typesVersion" to TYPES_VERSION,
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        )
        batch.set(db.collection("codes").document(code), mapOf("familyId" to ref.id))
        DEFAULT_TYPES.forEach { batch.set(ref.collection("types").document(), it.toFirestore()) }
        batch.commit().await()
        return Family(ref.id, childName, code, listOf(uid), mapOf(uid to role), typesVersion = TYPES_VERSION)
    }

    suspend fun joinFamily(uid: String, role: Role, code: String): Family {
        val familyId = db.collection("codes").document(normalizeCode(code)).get().await()
            .getString("familyId") ?: throw JoinException(JoinException.Reason.NOT_FOUND)
        val ref = families.document(familyId)
        try {
            ref.update(mapOf("members" to FieldValue.arrayUnion(uid), "memberRoles.$uid" to role.id)).await()
        } catch (e: FirebaseFirestoreException) {
            // Правила відхиляють приєднання, коли в сім'ї вже двоє.
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) throw JoinException(JoinException.Reason.FULL)
            throw e
        }
        return ref.get().await().toFamily()
    }

    fun observeFamily(familyId: String): Flow<Family> =
        families.document(familyId).snapshots().map { it.toFamily() }

    fun setPhoto(familyId: String, photo: String?) {
        families.document(familyId).update("photo", photo ?: FieldValue.delete())
    }

    fun setChildName(familyId: String, childName: String) {
        families.document(familyId).update("childName", childName)
    }

    fun setRole(familyId: String, uid: String, role: Role) {
        families.document(familyId).update("memberRoles.$uid", role.id)
    }

    suspend fun upgradeTypes(family: Family) {
        if (family.typesVersion >= TYPES_VERSION) return
        val ref = families.document(family.id)
        val types = ref.collection("types").get().await().documents.map { it.toEventType() }
        val before2 = family.typesVersion < 2
        val batch = db.batch()
        if (before2 && types.none { it.name == LAXATIVE.name }) {
            val order = (types.maxOfOrNull { it.order } ?: -1) + 1
            batch.set(ref.collection("types").document(), LAXATIVE.copy(order = order).toFirestore())
        }
        types.forEach { type ->
            val upgraded = when (type.name) {
                TOILET.name -> type.copy(
                    rule = if (before2 && type.rule == ReminderRule.Off) TOILET.rule else type.rule,
                    tags = type.tags.ifEmpty { TOILET.tags },
                    quick = true,
                )
                LAXATIVE.name -> type.copy(quick = true)
                else -> type
            }
            if (upgraded != type) batch.set(ref.collection("types").document(type.id), upgraded.toFirestore())
        }
        batch.update(ref, "typesVersion", TYPES_VERSION)
        batch.commit().await()
    }

    suspend fun leaveFamily(familyId: String, uid: String) {
        families.document(familyId)
            .update(mapOf("members" to FieldValue.arrayRemove(uid), "memberRoles.$uid" to FieldValue.delete()))
            .await()
    }
}
