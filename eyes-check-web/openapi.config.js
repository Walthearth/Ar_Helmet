import {generateService} from '@umijs/openapi'

generateService({
  requestLibPath:"@/request",
  schemaPath: "http://localhost:8706/api/v3/api-docs",
  serversPath:'./src'
})
