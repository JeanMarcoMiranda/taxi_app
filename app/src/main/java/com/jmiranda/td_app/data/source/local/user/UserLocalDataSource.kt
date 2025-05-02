package com.jmiranda.td_app.data.source.local.user

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.dataStore
import com.jmiranda.td_app.data.mapper.UserMapper
import com.jmiranda.td_app.data.proto.UserProto
import com.jmiranda.td_app.domain.model.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userProtoDataStore: DataStore<UserProto> by dataStore(
    fileName = "user_data.pb",
    serializer = UserProtoSerializer
)

class UserLocalDataSource(
    private val context: Context,
    private val userMapper: UserMapper
) {
    // Obtener el usuario como Flow
    fun getUser(): Flow<User?> {
        return context.userProtoDataStore.data
            .map { userProto ->
                if (userProto == UserProto.getDefaultInstance()) {
                    null
                } else {
                    userMapper.mapProtoToUser(userProto)
                }
            }
    }

    // Guardar un usuario
    suspend fun saveUser(user: User) {
        context.userProtoDataStore.updateData {
            userMapper.mapUserToProto(user)
        }
    }

    // Limpiar los datos del usuario
    suspend fun clearUser() {
        context.userProtoDataStore.updateData {
            UserProto.getDefaultInstance()
        }
    }
}