package com.bhimanijay.sevenanime.data.network

import java.net.InetAddress

object NetworkDiagnostics {

    suspend fun testAniListDns(): String {

        return try {

            val addresses =
                InetAddress.getAllByName(
                    "graphql.anilist.co"
                )

            if (addresses.isEmpty()) {

                "DNS FAILED: No addresses returned."
            } else {

                val resolved =
                    addresses.joinToString(
                        separator = ", "
                    ) {
                        it.hostAddress
                            ?: "unknown"
                    }

                "DNS SUCCESS: $resolved"
            }

        } catch (error: Exception) {

            "DNS FAILED: ${
                error.message
                    ?: error.javaClass.simpleName
            }"
        }
    }
}