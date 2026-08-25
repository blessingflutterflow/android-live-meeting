package church.wdf.nosipho.data.network

/** Mirrors web/src/api.ts's ApiError: status + the API's {error} code + a display message. */
class ApiException(
    val status: Int,
    val errorCode: String,
    message: String,
) : Exception(message)

/** Thrown when the device has no usable connection — distinct from a server-side ApiException. */
class NetworkUnavailableException(message: String) : Exception(message)
