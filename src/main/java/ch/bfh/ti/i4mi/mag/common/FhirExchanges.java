package ch.bfh.ti.i4mi.mag.common;

import lombok.experimental.UtilityClass;
import org.apache.camel.Exchange;
import org.openehealth.ipf.commons.ihe.fhir.Constants;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

import static org.openehealth.ipf.platform.camel.ihe.ws.HeaderUtils.getIncomingHttpHeaders;

/**
 * A utility class for FHIR exchanges.
 *
 * @author Quentin Ligier
 **/
@UtilityClass
public class FhirExchanges {

    public static @Nullable String readRequestHttpHeader(final String headerName,
                                                         final Exchange exchange,
                                                         final boolean removeIfFound) {
        final Map<String, String> httpHeaders = getIncomingHttpHeaders(exchange);

        String value = null;
        if (httpHeaders != null) {
            value = httpHeaders.get(headerName);
            if (value != null && removeIfFound) {
                httpHeaders.remove(headerName);
            }
        } else {
            // FHIR consumers do not populate the WS endpoint's INCOMING_HTTP_HEADERS Camel
            // header read above — they expose the request's HTTP headers in the
            // Constants.HTTP_INCOMING_HEADERS ("FhirHttpHeaders") map instead, keyed as
            // received from the client (so look up case-insensitively, per RFC 9110).
            // Without this branch, Authorization/IHE-SAML tokens on MHD query routes are
            // invisible to RequestHeadersForwarder.forwardAuthToken().
            @SuppressWarnings("unchecked")
            final Map<String, List<String>> fhirHeaders =
                    exchange.getIn().getHeader(Constants.HTTP_INCOMING_HEADERS, Map.class);
            if (fhirHeaders != null) {
                for (final var entry : fhirHeaders.entrySet()) {
                    if (entry.getKey().equalsIgnoreCase(headerName)
                            && entry.getValue() != null && !entry.getValue().isEmpty()) {
                        value = entry.getValue().get(0);
                        if (removeIfFound) {
                            fhirHeaders.remove(entry.getKey());
                        }
                        break;
                    }
                }
            }
            if (value == null) {
                final Object authHeader = exchange.getMessage().getHeader(headerName);
                if (authHeader != null) {
                    value = authHeader.toString();
                    if (removeIfFound) {
                        exchange.getMessage().removeHeader(headerName);
                    }
                }
            }
        }
        return value;
    }
}
