/** AI聊天 POST /ai/chat */
export declare function chat(params: API.chatParams, options?: {
    [key: string]: any;
}): Promise<import("axios").AxiosResponse<string[], any, {}>>;
