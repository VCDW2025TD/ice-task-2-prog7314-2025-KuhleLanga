package student.projects.memestreamapp.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

data class MemeDto(
    val id: String?,    // server id
    val caption: String,
    val imageUrl: String,
    val location: String?,
    val timestamp: Long,
    val userId: String
)

interface MemeApi {
    @GET("memes")
    suspend fun getMemes(): Response<List<MemeDto>>

    @POST("memes")
    suspend fun postMeme(@Body meme: MemeDto): Response<MemeDto>
}
