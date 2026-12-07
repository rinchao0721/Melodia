package com.lin0721.linmusic.core.dlna

import com.lin0721.linmusic.core.i18n.AppI18n
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

sealed interface DlnaSoapResult<out T> {
    data class Success<T>(val value: T) : DlnaSoapResult<T>

    sealed interface Failure : DlnaSoapResult<Nothing> {
        data class UpnpError(
            val httpCode: Int,
            val errorCode: Int?,
            val errorDescription: String?
        ) : Failure

        data class HttpError(val httpCode: Int, val message: String) : Failure
        data class NetworkError(val message: String, val cause: Throwable? = null) : Failure
        data class ParseError(val message: String) : Failure
    }
}

data class DlnaTransportInfo(
    val currentTransportState: String,
    val currentTransportStatus: String,
    val currentSpeed: String
)

data class DlnaPositionInfo(
    val trackDuration: String,
    val relTime: String,
    val absTime: String,
    val trackUri: String,
    val trackDurationMs: Long?,
    val relTimeMs: Long?,
    val absTimeMs: Long?
)

interface DlnaSoapApi {
    suspend fun setAVTransportUri(
        controlUrl: String,
        uri: String,
        metadata: String = "",
        instanceId: Int = 0
    ): DlnaSoapResult<Unit>

    suspend fun play(
        controlUrl: String,
        speed: String = "1",
        instanceId: Int = 0
    ): DlnaSoapResult<Unit>

    suspend fun pause(
        controlUrl: String,
        instanceId: Int = 0
    ): DlnaSoapResult<Unit>

    suspend fun stop(
        controlUrl: String,
        instanceId: Int = 0
    ): DlnaSoapResult<Unit>

    suspend fun seek(
        controlUrl: String,
        target: String,
        unit: String = "REL_TIME",
        instanceId: Int = 0
    ): DlnaSoapResult<Unit>

    suspend fun getTransportInfo(
        controlUrl: String,
        instanceId: Int = 0
    ): DlnaSoapResult<DlnaTransportInfo>

    suspend fun getPositionInfo(
        controlUrl: String,
        instanceId: Int = 0
    ): DlnaSoapResult<DlnaPositionInfo>

    suspend fun getVolume(
        controlUrl: String,
        channel: String = "Master",
        instanceId: Int = 0
    ): DlnaSoapResult<Int>

    suspend fun setVolume(
        controlUrl: String,
        volume: Int,
        channel: String = "Master",
        instanceId: Int = 0
    ): DlnaSoapResult<Unit>

    suspend fun getMute(
        controlUrl: String,
        channel: String = "Master",
        instanceId: Int = 0
    ): DlnaSoapResult<Boolean>

    suspend fun setMute(
        controlUrl: String,
        mute: Boolean,
        channel: String = "Master",
        instanceId: Int = 0
    ): DlnaSoapResult<Unit>

    suspend fun getProtocolInfo(controlUrl: String): DlnaSoapResult<List<String>>
}

class DlnaSoapClient(
    private val httpClient: OkHttpClient = defaultSoapHttpClient()
) : DlnaSoapApi {

    companion object {
        const val SERVICE_AV_TRANSPORT = "urn:schemas-upnp-org:service:AVTransport:1"
        const val SERVICE_RENDERING_CONTROL = "urn:schemas-upnp-org:service:RenderingControl:1"
        const val SERVICE_CONNECTION_MANAGER = "urn:schemas-upnp-org:service:ConnectionManager:1"

        private val XML_MEDIA_TYPE = "text/xml; charset=\"utf-8\"".toMediaType()

        fun defaultSoapHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    override suspend fun setAVTransportUri(
        controlUrl: String,
        uri: String,
        metadata: String,
        instanceId: Int
    ): DlnaSoapResult<Unit> = executeSoap(
        controlUrl = controlUrl,
        serviceType = SERVICE_AV_TRANSPORT,
        action = "SetAVTransportURI",
        args = listOf(
            "InstanceID" to instanceId.toString(),
            "CurrentURI" to uri,
            "CurrentURIMetaData" to metadata
        ),
        unitAction = true
    ) { DlnaSoapResult.Success(Unit) }

    override suspend fun play(
        controlUrl: String,
        speed: String,
        instanceId: Int
    ): DlnaSoapResult<Unit> = executeSoap(
        controlUrl = controlUrl,
        serviceType = SERVICE_AV_TRANSPORT,
        action = "Play",
        args = listOf(
            "InstanceID" to instanceId.toString(),
            "Speed" to speed
        ),
        unitAction = true
    ) { DlnaSoapResult.Success(Unit) }

    override suspend fun pause(
        controlUrl: String,
        instanceId: Int
    ): DlnaSoapResult<Unit> = executeSoap(
        controlUrl = controlUrl,
        serviceType = SERVICE_AV_TRANSPORT,
        action = "Pause",
        args = listOf("InstanceID" to instanceId.toString()),
        unitAction = true
    ) { DlnaSoapResult.Success(Unit) }

    override suspend fun stop(
        controlUrl: String,
        instanceId: Int
    ): DlnaSoapResult<Unit> = executeSoap(
        controlUrl = controlUrl,
        serviceType = SERVICE_AV_TRANSPORT,
        action = "Stop",
        args = listOf("InstanceID" to instanceId.toString()),
        unitAction = true
    ) { DlnaSoapResult.Success(Unit) }

    override suspend fun seek(
        controlUrl: String,
        target: String,
        unit: String,
        instanceId: Int
    ): DlnaSoapResult<Unit> = executeSoap(
        controlUrl = controlUrl,
        serviceType = SERVICE_AV_TRANSPORT,
        action = "Seek",
        args = listOf(
            "InstanceID" to instanceId.toString(),
            "Unit" to unit,
            "Target" to target
        ),
        unitAction = true
    ) { DlnaSoapResult.Success(Unit) }

    override suspend fun getTransportInfo(
        controlUrl: String,
        instanceId: Int
    ): DlnaSoapResult<DlnaTransportInfo> = executeSoap(
        controlUrl = controlUrl,
        serviceType = SERVICE_AV_TRANSPORT,
        action = "GetTransportInfo",
        args = listOf("InstanceID" to instanceId.toString())
    ) { root ->
        val state = root.findFirstDescendant("CurrentTransportState")?.textContent?.trim().orEmpty()
        val status = root.findFirstDescendant("CurrentTransportStatus")?.textContent?.trim().orEmpty()
        val speed = root.findFirstDescendant("CurrentSpeed")?.textContent?.trim().orEmpty()
        if (state.isEmpty() && status.isEmpty()) {
            DlnaSoapResult.Failure.ParseError(AppI18n.current.connectivity.dlnaTransportMissingState)
        } else {
            DlnaSoapResult.Success(DlnaTransportInfo(state, status, speed))
        }
    }

    override suspend fun getPositionInfo(
        controlUrl: String,
        instanceId: Int
    ): DlnaSoapResult<DlnaPositionInfo> = executeSoap(
        controlUrl = controlUrl,
        serviceType = SERVICE_AV_TRANSPORT,
        action = "GetPositionInfo",
        args = listOf("InstanceID" to instanceId.toString())
    ) { root ->
        val trackDuration = root.findFirstDescendant("TrackDuration")?.textContent?.trim().orEmpty()
        val relTime = root.findFirstDescendant("RelTime")?.textContent?.trim().orEmpty()
        val absTime = root.findFirstDescendant("AbsTime")?.textContent?.trim().orEmpty()
        val trackUri = root.findFirstDescendant("TrackURI")?.textContent?.trim().orEmpty()
        DlnaSoapResult.Success(
            DlnaPositionInfo(
                trackDuration = trackDuration,
                relTime = relTime,
                absTime = absTime,
                trackUri = trackUri,
                trackDurationMs = DlnaTime.parseDlnaTime(trackDuration),
                relTimeMs = DlnaTime.parseDlnaTime(relTime),
                absTimeMs = DlnaTime.parseDlnaTime(absTime)
            )
        )
    }

    override suspend fun getVolume(
        controlUrl: String,
        channel: String,
        instanceId: Int
    ): DlnaSoapResult<Int> = executeSoap(
        controlUrl = controlUrl,
        serviceType = SERVICE_RENDERING_CONTROL,
        action = "GetVolume",
        args = listOf(
            "InstanceID" to instanceId.toString(),
            "Channel" to channel
        )
    ) { root ->
        val raw = root.findFirstDescendant("CurrentVolume")?.textContent?.trim()
        val volume = raw?.toIntOrNull()
            ?: return@executeSoap DlnaSoapResult.Failure.ParseError(AppI18n.current.connectivity.dlnaInvalidVolume(raw.orEmpty()))
        DlnaSoapResult.Success(volume.coerceIn(0, 100))
    }

    override suspend fun setVolume(
        controlUrl: String,
        volume: Int,
        channel: String,
        instanceId: Int
    ): DlnaSoapResult<Unit> = executeSoap(
        controlUrl = controlUrl,
        serviceType = SERVICE_RENDERING_CONTROL,
        action = "SetVolume",
        args = listOf(
            "InstanceID" to instanceId.toString(),
            "Channel" to channel,
            "DesiredVolume" to volume.coerceIn(0, 100).toString()
        ),
        unitAction = true
    ) { DlnaSoapResult.Success(Unit) }

    override suspend fun getMute(
        controlUrl: String,
        channel: String,
        instanceId: Int
    ): DlnaSoapResult<Boolean> = executeSoap(
        controlUrl = controlUrl,
        serviceType = SERVICE_RENDERING_CONTROL,
        action = "GetMute",
        args = listOf(
            "InstanceID" to instanceId.toString(),
            "Channel" to channel
        )
    ) { root ->
        val raw = root.findFirstDescendant("CurrentMute")?.textContent?.trim()
            ?: return@executeSoap DlnaSoapResult.Failure.ParseError(AppI18n.current.connectivity.dlnaMuteMissingField)
        val muted = raw == "1" || raw.equals("true", ignoreCase = true)
        DlnaSoapResult.Success(muted)
    }

    override suspend fun setMute(
        controlUrl: String,
        mute: Boolean,
        channel: String,
        instanceId: Int
    ): DlnaSoapResult<Unit> = executeSoap(
        controlUrl = controlUrl,
        serviceType = SERVICE_RENDERING_CONTROL,
        action = "SetMute",
        args = listOf(
            "InstanceID" to instanceId.toString(),
            "Channel" to channel,
            "DesiredMute" to if (mute) "1" else "0"
        ),
        unitAction = true
    ) { DlnaSoapResult.Success(Unit) }

    override suspend fun getProtocolInfo(controlUrl: String): DlnaSoapResult<List<String>> = executeSoap(
        controlUrl = controlUrl,
        serviceType = SERVICE_CONNECTION_MANAGER,
        action = "GetProtocolInfo",
        args = emptyList()
    ) { root ->
        val sinkRaw = root.findFirstDescendant("Sink")?.textContent.orEmpty()
        val protocols = sinkRaw.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        DlnaSoapResult.Success(protocols)
    }

    internal fun buildSoapEnvelope(
        serviceType: String,
        action: String,
        args: List<Pair<String, String>>
    ): String = buildString {
        append("""<?xml version="1.0" encoding="utf-8"?>""")
        append("""<s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">""")
        append("""<s:Body>""")
        append("""<u:$action xmlns:u="${DlnaXml.escape(serviceType)}">""")
        for ((key, value) in args) {
            append("<$key>${DlnaXml.escape(value)}</$key>")
        }
        append("</u:$action>")
        append("</s:Body>")
        append("</s:Envelope>")
    }

    private suspend fun <T> executeSoap(
        controlUrl: String,
        serviceType: String,
        action: String,
        args: List<Pair<String, String>>,
        unitAction: Boolean = false,
        parser: (DlnaXmlElement) -> DlnaSoapResult<T>
    ): DlnaSoapResult<T> = withContext(Dispatchers.IO) {
        val envelope = buildSoapEnvelope(serviceType, action, args)
        val request = try {
            Request.Builder()
                .url(controlUrl)
                .header("SOAPACTION", "\"$serviceType#$action\"")
                .post(envelope.toRequestBody(XML_MEDIA_TYPE))
                .build()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return@withContext DlnaSoapResult.Failure.NetworkError(
                message = e.message ?: AppI18n.current.connectivity.dlnaInvalidControlUrl,
                cause = e
            )
        }

        try {
            httpClient.newCall(request).execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    if (response.code == 500) {
                        parseUpnpError(response.code, bodyText)?.let { return@withContext it }
                    }
                    return@withContext DlnaSoapResult.Failure.HttpError(
                        httpCode = response.code,
                        message = response.message.ifBlank { "HTTP ${response.code}" }
                    )
                }

                // 部分设备对 Play/Stop 等动作返回 200 空包体，无返回值动作不能因此判失败
                val xmlRoot = DlnaXml.parse(bodyText)
                    ?: return@withContext if (unitAction) {
                        @Suppress("UNCHECKED_CAST")
                        DlnaSoapResult.Success(Unit) as DlnaSoapResult<T>
                    } else {
                        DlnaSoapResult.Failure.ParseError(AppI18n.current.connectivity.dlnaSoapParseFailed)
                    }
                parser(xmlRoot)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            DlnaSoapResult.Failure.NetworkError(
                message = e.message ?: AppI18n.current.connectivity.dlnaSoapRequestFailed,
                cause = e
            )
        }
    }

    private fun parseUpnpError(httpCode: Int, bodyText: String): DlnaSoapResult.Failure.UpnpError? {
        val root = DlnaXml.parse(bodyText) ?: return null
        val upnpError = root.findFirstDescendant("UPnPError") ?: return null
        val errorCode = upnpError.findFirstDescendant("errorCode")?.textContent?.trim()?.toIntOrNull()
        val errorDesc = upnpError.findFirstDescendant("errorDescription")?.textContent?.trim()
        return DlnaSoapResult.Failure.UpnpError(httpCode, errorCode, errorDesc)
    }
}