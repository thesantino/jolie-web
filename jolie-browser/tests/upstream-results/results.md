# Jolie's own tests: JVM and browser

- date: 2026-12-03T18:10:55.626Z
- tests: C:\Users\onitn\Desktop\jolie-web\jolie\test
- browser: Chromium 159.0.8154.6, build in C:\Users\onitn\Desktop\jolie-web\jolie\jolie-browser\target\teavm-js

| unit | JVM | browser | notes |
|---|---|---|---|
| primitives/comparisons.ol | - | pass |  |
| primitives/constant-assignment.ol | - | pass |  |
| primitives/constant-deep-copy.ol | - | pass |  |
| primitives/constant-reference-to.ol | - | pass |  |
| primitives/correlation_set.ol | - | pass |  |
| primitives/deepCopy.ol | - | pass |  |
| primitives/defined.ol | - | pass |  |
| primitives/embedded_js.ol | - | skip | embeds JavaScript code (a script engine on the JVM) |
| primitives/expressions.ol | - | pass |  |
| primitives/extend-typelinked.ol | - | pass |  |
| primitives/extend-typelinked2.ol | - | pass |  |
| primitives/extender.ol | - | pass |  |
| primitives/extender2.ol | - | pass |  |
| primitives/extender3.ol | - | pass |  |
| primitives/faultHandling.ol | - | pass |  |
| primitives/for.ol | - | pass |  |
| primitives/for_pointer.ol | - | pass |  |
| primitives/foreach_array.ol | - | pass |  |
| primitives/foreach_nodes.ol | - | pass |  |
| primitives/foreach_nodes_parallel.ol | - | pass |  |
| primitives/global-array.ol | - | pass |  |
| primitives/if-expression.ol | - | pass |  |
| primitives/import.ol | - | skip | JAP archives (jap: URLs and zip file systems) |
| primitives/init_fault.ol | - | pass |  |
| primitives/inline_trees.ol | - | pass |  |
| primitives/instanceof.ol | - | pass |  |
| primitives/interfaceExtender.ol | - | pass |  |
| primitives/internal_service.ol | - | pass |  |
| primitives/jap-new-syntax.ol | - | skip | JAP archives (jap: URLs and zip file systems) |
| primitives/jap.ol | - | skip | JAP archives (jap: URLs and zip file systems) |
| primitives/newline_sequences.ol | - | pass |  |
| primitives/operations.ol | - | pass |  |
| primitives/rec-calls.ol | - | FAIL | browser: FAILED (TypeMismatch): Internal server error |
| primitives/redirection.ol | - | skip | http with its default format, xml (XML) |
| primitives/response-initialization.ol | - | pass |  |
| primitives/self-call.ol | - | pass |  |
| primitives/service_block.ol | - | pass |  |
| primitives/service_node.ol | - | pass |  |
| primitives/solicit_response_expression.ol | - | pass |  |
| primitives/spawn.ol | - | pass |  |
| primitives/sr_timeout.ol | - | pass |  |
| primitives/test-template.ol | - | pass |  |
| primitives/triple_scope_IOException.ol | - | pass |  |
| primitives/triple_scope_myfault.ol | - | pass |  |
| primitives/types.ol | - | pass |  |
| primitives/with.ol | - | pass |  |
| library/args.ol | - | pass |  |
| library/converter.ol | - | pass |  |
| library/database.ol | - | skip | Database service (JDBC) |
| library/embedded-database.ol | - | skip | Database service (JDBC) |
| library/files-yaml.ol | - | pass |  |
| library/files.ol | - | skip | also reads a file with format xml (XML) |
| library/inspector.ol | - | FAIL | browser: FAILED (TestFailed): Operation owOperation1 has an unexpected documentation one-way op1 documentation |
| library/joliedoc-lib.ol | - | pass |  |
| library/joliemock.ol | - | skip | JolieMock uses the Mustache service (library not ported) |
| library/json-schema.ol | - | skip | JSON Schema validation (removed: reflection-based library) |
| library/json_utils.ol | - | skip | also tests validateJson (removed, see json-schema) |
| library/message_digest.ol | - | pass |  |
| library/metajolie-include.ol | - | FAIL | browser: FAILED (TestFailed): Expected documentation for field of type T2 it should be "documentation of field", found "" |
| library/metajolie.ol | - | FAIL | browser: FAILED (TestFailed): Expected documentation for field of type T2 it should be "documentation of field", found "" |
| library/metarender-code.ol | - | skip | MetaRenderCode uses the Mustache service (library not ported) |
| library/metarender_old_syntax.ol | - | pass |  |
| library/metarender_old_syntax2.ol | - | pass |  |
| library/monitor.ol | - | pass |  |
| library/mustache.ol | - | skip | Mustache service (library not ported) |
| library/openapi.ol | - | skip | also uses validateJson (removed, see json-schema) |
| library/reflection.ol | - | pass |  |
| library/runtime-properties.ol | - | pass |  |
| library/runtime.ol | - | pass |  |
| library/string-utils.ol | - | pass |  |
| library/time.ol | - | pass |  |
| library/trees.ol | - | pass |  |
| library/uri_templates.ol | - | pass |  |
| library/values.ol | - | pass |  |
| library/vectors.ol | - | pass |  |
| library/xml_utils.ol | - | skip | XML (stubs only) |
| library/zip_utils.ol | - | pass |  |
| extensions/auto.ol | - | pass |  |
| extensions/http_cookies.ol | - | skip | http with its default format, xml (XML) |
| extensions/http_features.ol | - | skip | http with its default format, xml (XML) |
| extensions/http_get.ol | - | skip | http with its default format, xml (XML) |
| extensions/http_json.ol | - | FAIL | browser: FAILED (TestFailed): Both type AB and BA does not fit correct response. |
| extensions/http_osc.ol | - | skip | http with its default format, xml (XML) |
| extensions/http_post.ol | - | skip | http with its default format, xml (XML) |
| extensions/http_template.ol | - | skip | http with format xml (XML) |
| extensions/include_http.ol | - | skip | includes a file from an http URL served by a Jolie program: the browser fetches URLs itself, outside the virtual network |
| extensions/local.ol | - | pass |  |
| extensions/localsocket.ol | - | skip | local (Unix domain) sockets |
| extensions/server.ol | - | skip | SOAP (XML) |
| extensions/soap.ol | - | skip | SOAP (XML) |
| extensions/soap_server_concurrent_calls.ol | - | skip | SOAP (XML) |
| extensions/xmlrpc.ol | - | skip | XML-RPC (XML) |
| services/jester.ol | - | FAIL | browser: FAILED (TypeMismatch): Internal server error |
| services/jester_configurator.ol | - | pass |  |
| services/joliemock.ol | - | skip | JolieMock uses the Mustache service (library not ported) |
| services/openapi2jolie.ol | - | pass |  |
| tools/jolie2openapi.ol | - | FAIL | browser: FAILED (TestFailed): Wrong openapi generation |

Browser: 62 passed, 7 failed, 28 skipped
