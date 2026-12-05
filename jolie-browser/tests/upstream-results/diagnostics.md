# Jolie's own tests: what the failing units compare

- date: 2026-12-05T12:21:03.542Z
- tests: C:\Users\onitn\Desktop\jolie-web\jolie\test
- JVM: Jolie 1.13.4  (C) 2006-2026 the Jolie developers
- browser: Chromium 159.0.8154.6, build in C:\Users\onitn\Desktop\jolie-web\jolie\jolie-browser\target\teavm-js

## inspector

Units: library/inspector.ol. Checked: operations of the input port of library/private/inspector/types_6.ol, in the order of inspectPorts; the unit expects owOperation2's documentation in operations[0].

| JVM | browser |
|---|---|
| operations[0] owOperation2: "a backward comment for the request" | operations[0] owOperation1: "one-way op1 documentation" |
| operations[1] owOperation1: "one-way op1 documentation" | operations[1] owOperation2: "a backward comment for the request" |
| operations[2] rrOperation1: "request-response op1 documentation" | operations[2] rrOperation1: "request-response op1 documentation" |
| operations[3] rrOperation2: "request-response op2 documentation" | operations[3] rrOperation2: "request-response op2 documentation" |

Browser compared with the JVM: **same items, in another order**
Full outputs: diagnostics/inspector.jvm.txt, diagnostics/inspector.browser.txt

## metajolie

Units: library/metajolie.ol, library/metajolie-include.ol. Checked: fields of type T2 of library/private/sample_service.ol, in the order of getInputPortMetaData; the units expect "documentation of field" in sub_type[0].

| JVM | browser |
|---|---|
| T2.sub_type[0] field: "documentation of field" | T2.sub_type[0] recursion: "" |
| T2.sub_type[1] recursion: "" | T2.sub_type[1] field: "documentation of field" |

Browser compared with the JVM: **same items, in another order**
Full outputs: diagnostics/metajolie.jvm.txt, diagnostics/metajolie.browser.txt

## http_json

Units: extensions/http_json.ol. Checked: responses of AB and BA of extensions/private/http_json_server.ol over http/json, compared with the unit's expected string.

**JVM**

- AB: equal as in the unit: true; compared with the expected JSON: identical
- BA: equal as in the unit: true; compared with the expected JSON: identical

**Browser**

- AB: equal as in the unit: false; compared with the expected JSON: same content, keys in another order in 1 objects
      $.sameName: [sameName, anArray] instead of [anArray, sameName]
- BA: equal as in the unit: false; compared with the expected JSON: same content, keys in another order in 1 objects
      $.sameName: [sameName, anArray] instead of [anArray, sameName]

Full outputs: diagnostics/http_json.jvm.txt, diagnostics/http_json.browser.txt

## jolie2openapi

Units: tools/jolie2openapi.ol. Checked: the four OpenAPI files generated as in the unit (3.0, 2.0, level0 3.0, level0 2.0), compared with the expected files.

**JVM**

- openapi3: equal as in the unit: true; compared with the expected JSON: identical
- openapi2: equal as in the unit: true; compared with the expected JSON: identical
- level0-openapi3: equal as in the unit: true; compared with the expected JSON: identical
- level0-openapi2: equal as in the unit: true; compared with the expected JSON: identical

**Browser**

- openapi3: equal as in the unit: false; compared with the expected JSON: same content, keys in another order in 19 objects
      $: [openapi, servers, tags, info, paths, components] instead of [components, servers, openapi, paths, info, tags]
      $.components.schemas: [GetAddressRequest, GetPersonListResponse, ErrorType, GetPersonListRequest, GetAddressResponse] instead of [GetAddressResponse, GetPersonListRequest, ErrorType, GetAddressRequest, GetPersonListResponse]
      $.components.schemas.ErrorType.properties: [faultName, message] instead of [message, faultName]
      $.components.schemas.GetAddressRequest.properties: [name, surname] instead of [surname, name]
      $.components.schemas.GetPersonListResponse.properties.person: [items, type, minItems] instead of [minItems, type, items]
      … and 14 more
- openapi2: equal as in the unit: false; compared with the expected JSON: same content, keys in another order in 14 objects
      $: [definitions, basePath, host, tags, swagger, paths, info, schemes] instead of [basePath, paths, host, schemes, definitions, swagger, info, tags]
      $.paths: [/addresses, /people] instead of [/people, /addresses]
      $.paths./people.get: [operationId, responses, produces, consumes, tags, parameters, description] instead of [produces, description, operationId, responses, parameters, tags, consumes]
      $.paths./people.get.parameters[0]: [type, name, in, required] instead of [in, name, type, required]
      $.paths./addresses.get: [operationId, responses, produces, consumes, tags, parameters, description] instead of [produces, description, operationId, responses, parameters, tags, consumes]
      … and 9 more
- level0-openapi3: equal as in the unit: false; compared with the expected JSON: same content, keys in another order in 14 objects
      $: [openapi, servers, tags, info, paths, components] instead of [components, servers, openapi, paths, info, tags]
      $.components.schemas: [GetAddressRequest, GetPersonListResponse, ErrorType, GetPersonListRequest, GetAddressResponse] instead of [GetAddressResponse, GetPersonListRequest, ErrorType, GetAddressRequest, GetPersonListResponse]
      $.components.schemas.ErrorType.properties: [faultName, message] instead of [message, faultName]
      $.components.schemas.GetAddressRequest.properties: [name, surname] instead of [surname, name]
      $.components.schemas.GetPersonListResponse.properties.person: [items, type, minItems] instead of [minItems, type, items]
      … and 9 more
- level0-openapi2: equal as in the unit: false; compared with the expected JSON: same content, keys in another order in 12 objects
      $: [definitions, basePath, host, tags, swagger, paths, info, schemes] instead of [basePath, paths, host, schemes, definitions, swagger, info, tags]
      $.paths./getPersonList.post: [operationId, responses, produces, consumes, tags, parameters, description] instead of [produces, description, operationId, responses, parameters, tags, consumes]
      $.paths./getPersonList.post.parameters[0]: [schema, name, in] instead of [schema, in, name]
      $.paths./getAddress.post: [operationId, responses, produces, consumes, tags, parameters, description] instead of [produces, description, operationId, responses, parameters, tags, consumes]
      $.paths./getAddress.post.parameters[0]: [schema, name, in] instead of [schema, in, name]
      … and 7 more

Full outputs: diagnostics/jolie2openapi.jvm.txt, diagnostics/jolie2openapi.browser.txt

## lifecycle: "Sending Channel is closed"

Each case in the browser as normal and with keepEmbedded, both with diagnostics (see the header of diagnose-upstream.js); the copies also on the JVM.

| case | run | result | collection of an interpreter reported |
|---|---|---|---|
| rec-calls | browser, as normal | FAILED (TypeMismatch): Internal server error | a local channel found its interpreter garbage collected: RecService (Main -> Main -> rec-calls.ol -> Main -> RecService -> RecService) |
| rec-calls | browser, keepEmbedded | PASSED | no |
| jester | browser, as normal | FAILED (TypeMismatch): Internal server error | a local channel found its interpreter garbage collected: jolie2openapi.ol (Main -> Main -> jester.ol -> Main -> jolie2openapi.ol -> jolie2openapi.ol) |
| jester | browser, keepEmbedded | FAILED (TypeMismatch): Internal server error | no |
| rec-progress | JVM | PASSED (1000 calls to RecService) | - |
| rec-progress | browser, as normal | PASSED (1000 calls to RecService) | no |
| rec-progress | browser, keepEmbedded | PASSED (1000 calls to RecService) | no |
| rec-first | JVM | PASSED (1000 calls to RecService) | - |
| rec-first | browser, as normal | PASSED (1000 calls to RecService) | no |
| rec-first | browser, keepEmbedded | PASSED (1000 calls to RecService) | no |

Cases: rec-calls: the unit primitives/rec-calls.ol, unchanged; jester: the unit services/jester.ol, unchanged; rec-progress: a copy of the services of rec-calls: 1000 calls to ConcService, then 1000 to RecService, reporting the call that fails; rec-first: the same copy, with the calls to RecService first (no calls to ConcService before).

Full outputs: diagnostics/lifecycle-<case>.<run>.txt
