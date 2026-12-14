import 'axios'

declare module 'axios' {
  export interface AxiosRequestConfig {
    requestType?: 'json' | 'form' | 'multipart'
  }
}
