package com.jmiranda.td_app.data.mapper

import com.jmiranda.td_app.data.proto.UserProto
import com.jmiranda.td_app.domain.model.User

class UserMapper {
    fun mapProtoToUser(userProto: UserProto): User {
        return User(
            id = userProto.id,
            name = userProto.name,
            lastname = userProto.lastname,
            username = userProto.username,
            email = userProto.email,
            account_status = userProto.accountStatus,
            presence_status = userProto.presenceStatus,
            is_admin = userProto.isAdmin,
            created_at = userProto.createdAt,
            make = if (userProto.hasMake()) userProto.make else null,
            model = if (userProto.hasModel()) userProto.model else null,
            color = if (userProto.hasColor()) userProto.color else null,
            plate = if (userProto.hasPlate()) userProto.plate else null,
            number = if (userProto.hasNumber()) userProto.number else null,
            latitude = if (userProto.hasLatitude()) userProto.latitude else null,
            longitude = if (userProto.hasLongitude()) userProto.longitude else null
        )
    }

    fun mapUserToProto(user: User): UserProto {
        return UserProto.newBuilder()
            .setId(user.id)
            .setName(user.name)
            .setLastname(user.lastname)
            .setUsername(user.username)
            .setEmail(user.email)
            .setAccountStatus(user.account_status)
            .setPresenceStatus(user.presence_status)
            .setIsAdmin(user.is_admin)
            .setCreatedAt(user.created_at)
            .apply {
                user.make?.let { setMake(it) }
                user.model?.let { setModel(it) }
                user.color?.let { setColor(it) }
                user.plate?.let { setPlate(it) }
                user.number?.let { setNumber(it) }
                user.latitude?.let { setLatitude(it) }
                user.longitude?.let { setLongitude(it) }
            }
            .build()
    }
}