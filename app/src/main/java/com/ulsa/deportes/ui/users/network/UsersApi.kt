package com.ulsa.deportes.ui.users.network

import com.ulsa.deportes.ui.users.model.AppUser
import com.ulsa.deportes.ui.users.model.Coordinator
import com.ulsa.deportes.ui.users.model.PermissionsRequest
import com.ulsa.deportes.ui.users.model.RoleRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

/** Las llamadas de usuarios, roles y permisos. Las separé para no revolverlas con las de equipos. */
interface UsersApi {
    @GET("users")
    suspend fun getUsers(): List<AppUser>

    @GET("roles")
    suspend fun getRoles(): List<String>

    @PUT("users/{id}/role")
    suspend fun changeRole(@Path("id") userId: String, @Body request: RoleRequest): AppUser

    @GET("coordinators")
    suspend fun getCoordinators(): List<Coordinator>

    @PUT("coordinators/{id}/permissions")
    suspend fun changePermissions(@Path("id") id: String, @Body request: PermissionsRequest): Coordinator
}
