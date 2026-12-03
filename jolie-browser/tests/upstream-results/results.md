# Jolie's own tests: JVM and browser

- date: 2026-12-03T22:47:56.715Z
- tests: C:\Users\onitn\Desktop\jolie-web\jolie\test
- JVM: Jolie 1.13.4  (C) 2006-2026 the Jolie developers
- browser: Chromium 159.0.8154.6, build in C:\Users\onitn\Desktop\jolie-web\jolie\jolie-browser\target\teavm-js

| unit | JVM | browser | notes |
|---|---|---|---|
| primitives/comparisons.ol | pass | pass |  |
| primitives/constant-assignment.ol | pass | pass |  |
| primitives/constant-deep-copy.ol | pass | pass |  |
| primitives/constant-reference-to.ol | pass | pass |  |
| primitives/correlation_set.ol | pass | pass |  |
| primitives/deepCopy.ol | pass | pass |  |
| primitives/defined.ol | pass | pass |  |
| primitives/embedded_js.ol | pass | skip | embeds JavaScript code (a script engine on the JVM) |
| primitives/expressions.ol | pass | pass |  |
| primitives/extend-typelinked.ol | pass | pass |  |
| primitives/extend-typelinked2.ol | pass | pass |  |
| primitives/extender.ol | pass | pass |  |
| primitives/extender2.ol | pass | pass |  |
| primitives/extender3.ol | pass | pass |  |
| primitives/faultHandling.ol | pass | pass |  |
| primitives/for.ol | pass | pass |  |
| primitives/for_pointer.ol | pass | pass |  |
| primitives/foreach_array.ol | pass | pass |  |
| primitives/foreach_nodes.ol | pass | pass |  |
| primitives/foreach_nodes_parallel.ol | pass | pass |  |
| primitives/global-array.ol | pass | pass |  |
| primitives/if-expression.ol | pass | pass |  |
| primitives/import.ol | pass | skip | JAP archives (jap: URLs and zip file systems) |
| primitives/init_fault.ol | pass | pass |  |
| primitives/inline_trees.ol | pass | pass |  |
| primitives/instanceof.ol | pass | pass |  |
| primitives/interfaceExtender.ol | pass | pass |  |
| primitives/internal_service.ol | pass | pass |  |
| primitives/jap-new-syntax.ol | pass | skip | JAP archives (jap: URLs and zip file systems) |
| primitives/jap.ol | pass | skip | JAP archives (jap: URLs and zip file systems) |
| primitives/newline_sequences.ol | pass | pass |  |
| primitives/operations.ol | pass | pass |  |
| primitives/rec-calls.ol | pass | FAIL | browser: FAILED (TypeMismatch): Internal server error |
| primitives/redirection.ol | pass | skip | http with its default format, xml (XML) |
| primitives/response-initialization.ol | pass | pass |  |
| primitives/self-call.ol | pass | pass |  |
| primitives/service_block.ol | pass | pass |  |
| primitives/service_node.ol | pass | pass |  |
| primitives/solicit_response_expression.ol | pass | pass |  |
| primitives/spawn.ol | pass | pass |  |
| primitives/sr_timeout.ol | pass | pass |  |
| primitives/test-template.ol | pass | pass |  |
| primitives/triple_scope_IOException.ol | pass | pass |  |
| primitives/triple_scope_myfault.ol | pass | pass |  |
| primitives/types.ol | pass | pass |  |
| primitives/with.ol | pass | pass |  |
| library/args.ol | pass | pass |  |
| library/converter.ol | pass | pass |  |
| library/database.ol | pass | skip | Database service (JDBC) |
| library/embedded-database.ol | FAIL | skip | JVM: FAILED (TypeMismatch): Internal server error; Database service (JDBC) |
| library/files-yaml.ol | pass | pass |  |
| library/files.ol | pass | skip | also reads a file with format xml (XML) |
| library/inspector.ol | pass | FAIL | browser: FAILED (TestFailed): Operation owOperation1 has an unexpected documentation one-way op1 documentation |
| library/joliedoc-lib.ol | pass | pass |  |
| library/joliemock.ol | pass | skip | JolieMock uses the Mustache service (library not ported) |
| library/json-schema.ol | pass | skip | JSON Schema validation (removed: reflection-based library) |
| library/json_utils.ol | pass | skip | also tests validateJson (removed, see json-schema) |
| library/message_digest.ol | pass | pass |  |
| library/metajolie-include.ol | pass | FAIL | browser: FAILED (TestFailed): Expected documentation for field of type T2 it should be "documentation of field", found "" |
| library/metajolie.ol | pass | FAIL | browser: FAILED (TestFailed): Expected documentation for field of type T2 it should be "documentation of field", found "" |
| library/metarender-code.ol | pass | skip | MetaRenderCode uses the Mustache service (library not ported) |
| library/metarender_old_syntax.ol | pass | pass |  |
| library/metarender_old_syntax2.ol | pass | pass |  |
| library/monitor.ol | pass | pass |  |
| library/mustache.ol | pass | skip | Mustache service (library not ported) |
| library/openapi.ol | pass | skip | also uses validateJson (removed, see json-schema) |
| library/reflection.ol | pass | pass |  |
| library/runtime-properties.ol | pass | pass |  |
| library/runtime.ol | pass | pass |  |
| library/string-utils.ol | pass | pass |  |
| library/time.ol | pass | pass |  |
| library/trees.ol | pass | pass |  |
| library/uri_templates.ol | pass | pass |  |
| library/values.ol | pass | pass |  |
| library/vectors.ol | pass | pass |  |
| library/xml_utils.ol | pass | skip | XML (stubs only) |
| library/zip_utils.ol | pass | pass |  |
| extensions/auto.ol | pass | pass |  |
| extensions/http_cookies.ol | pass | skip | http with its default format, xml (XML) |
| extensions/http_features.ol | pass | skip | http with its default format, xml (XML) |
| extensions/http_get.ol | pass | skip | http with its default format, xml (XML) |
| extensions/http_json.ol | pass | FAIL | browser: FAILED (TestFailed): Both type AB and BA does not fit correct response. |
| extensions/http_osc.ol | pass | skip | http with its default format, xml (XML) |
| extensions/http_post.ol | pass | skip | http with its default format, xml (XML) |
| extensions/http_template.ol | pass | skip | http with format xml (XML) |
| extensions/include_http.ol | pass | skip | includes a file from an http URL served by a Jolie program: the browser fetches URLs itself, outside the virtual network |
| extensions/local.ol | pass | pass |  |
| extensions/localsocket.ol | pass | skip | local (Unix domain) sockets |
| extensions/server.ol | pass | skip | SOAP (XML) |
| extensions/soap.ol | pass | skip | SOAP (XML) |
| extensions/soap_server_concurrent_calls.ol | pass | skip | SOAP (XML) |
| extensions/xmlrpc.ol | pass | skip | XML-RPC (XML) |
| services/jester.ol | pass | FAIL | browser: FAILED (TypeMismatch): Internal server error |
| services/jester_configurator.ol | pass | pass |  |
| services/joliemock.ol | pass | skip | JolieMock uses the Mustache service (library not ported) |
| services/openapi2jolie.ol | pass | pass |  |
| tools/jolie2openapi.ol | pass | FAIL | browser: FAILED (TestFailed): Wrong openapi generation |

JVM: 96 passed, 1 failed, 0 skipped

Browser: 62 passed, 7 failed, 28 skipped
