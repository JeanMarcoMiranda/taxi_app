package com.jmiranda.td_app.data.source.local.user

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import com.google.protobuf.InvalidProtocolBufferException
import com.jmiranda.td_app.data.proto.UserProto
import java.io.InputStream
import java.io.OutputStream

object UserProtoSerializer : Serializer<UserProto> {
    override val defaultValue: UserProto = UserProto.getDefaultInstance()

    override suspend fun readFrom(input: InputStream): UserProto {
        try {
            return UserProto.parseFrom(input)
        } catch (e: InvalidProtocolBufferException) {
            throw CorruptionException("No se puede leer el proto", e)
        }
    }

    override suspend fun writeTo(t: UserProto, output: OutputStream) {
        t.writeTo(output)
    }
}