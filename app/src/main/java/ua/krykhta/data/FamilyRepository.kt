package ua.krykhta.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import ua.krykhta.domain.DEFAULT_TYPES
import ua.krykhta.domain.HEIGHT
import ua.krykhta.domain.LAXATIVE
import ua.krykhta.domain.MEDICINE
import ua.krykhta.domain.SLEEP
import ua.krykhta.domain.WEIGHT
import ua.krykhta.domain.TEMPERATURE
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
        val typeRefs = DEFAULT_TYPES.map { ref.collection("types").document() }
        val toiletId = typeRefs[DEFAULT_TYPES.indexOf(TOILET)].id
        DEFAULT_TYPES.zip(typeRefs).forEach { (type, typeRef) ->
            batch.set(typeRef, (if (type == LAXATIVE) type.copy(effectTypeId = toiletId) else type).toFirestore())
        }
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

    // Кожна зміна застосовується лише раз, щоб не перезаписати те, що батьки змінили самі.
    suspend fun upgradeTypes(family: Family) {
        if (family.typesVersion >= TYPES_VERSION) return
        val ref = families.document(family.id)
        val typesRef = ref.collection("types")
        val types = typesRef.get().await().documents.map { it.toEventType() }
        val before2 = family.typesVersion < 2
        val before3 = family.typesVersion < 3
        val before4 = family.typesVersion < 4
        val before5 = family.typesVersion < 5
        val before6 = family.typesVersion < 6
        val toiletId = types.firstOrNull { it.name == TOILET.name }?.id
        val batch = db.batch()
        var order = (types.maxOfOrNull { it.order } ?: -1) + 1
        val added = buildList {
            if (before2) add(LAXATIVE)
            if (before4) addAll(listOf(WEIGHT, HEIGHT))
        }
        added.filter { new -> types.none { it.name == new.name } }.forEach { new ->
            val type = if (new == LAXATIVE) new.copy(effectTypeId = toiletId) else new
            batch.set(typesRef.document(), type.copy(order = order++).toFirestore())
        }
        types.forEach { type ->
            val upgraded = when (type.name) {
                TOILET.name -> type.copy(
                    rule = if (before2 && type.rule == ReminderRule.Off) TOILET.rule else type.rule,
                    tags = if (before3) type.tags.ifEmpty { TOILET.tags } else type.tags,
                    quick = before3 || type.quick,
                )
                LAXATIVE.name -> type.copy(
                    quick = before3 || type.quick,
                    unit = when {
                        before4 && type.unit == null -> LAXATIVE.unit
                        before5 && type.unit == "мл" -> LAXATIVE.unit
                        else -> type.unit
                    },
                    effectTypeId = if (before4) type.effectTypeId ?: toiletId else type.effectTypeId,
                )
                MEDICINE.name -> if (before4) type.copy(unit = type.unit ?: MEDICINE.unit) else type
                SLEEP.name -> if (before4) type.copy(hasEnd = true) else type
                TEMPERATURE.name -> if (before6) type.copy(unit = type.unit ?: TEMPERATURE.unit) else type
                else -> type
            }
            if (upgraded != type) batch.set(typesRef.document(type.id), upgraded.toFirestore())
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
