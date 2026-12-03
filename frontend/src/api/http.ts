import { buildQuery, type QueryParams } from "./query";
import { batchForRequest } from "../simulation/runScope";

/** 后端返回的错误：4xx 的 message 就是后端那句文字说明，5xx 只给通用提示。 */
export class ApiError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}

async function readMessage(response: Response): Promise<string> {
  if (response.status >= 500) {
    return `服务器内部错误（${response.status}）`;
  }
  const text = (await response.text()).trim();
  return text || `请求失败（${response.status}）`;
}

export async function getJson<T>(path: string, params?: QueryParams): Promise<T> {
  const url = path + buildQuery(params);
  const run = batchForRequest(path);
  const response = run ? await fetch(url, { headers: { "X-Simulation-Run": run } }) : await fetch(url);
  if (!response.ok) {
    throw new ApiError(response.status, await readMessage(response));
  }
  return (await response.json()) as T;
}

let csrfToken: string | null = null;

export function setCsrfToken(token: string | null) {
  csrfToken = token;
}

export interface SendOptions {
  params?: QueryParams;
  body?: unknown;
  headers?: Record<string, string>;
  keepalive?: boolean;
}

/** 响应是 JSON 就解析；是纯文本就原样返回字符串；空响应返回 undefined。 */
async function parseBody<T>(response: Response): Promise<T> {
  const text = await response.text();
  if (!text) {
    return undefined as T;
  }
  try {
    return JSON.parse(text) as T;
  } catch {
    return text as unknown as T;
  }
}

/** POST / PUT / DELETE：有 body 时按 JSON 发送；错误处理与 getJson 一致。 */
export async function sendJson<T>(
  method: "POST" | "PUT" | "PATCH" | "DELETE",
  path: string,
  options: SendOptions = {},
): Promise<T> {
  const headers: Record<string, string> = { ...options.headers };
  const init: RequestInit = { method };
  if (options.keepalive) init.keepalive = true;
  if (csrfToken) headers["X-XSRF-TOKEN"] = csrfToken;
  if (options.body !== undefined) {
    headers["Content-Type"] = "application/json";
    init.body = JSON.stringify(options.body);
  }
  if (Object.keys(headers).length) init.headers = headers;
  const response = await fetch(path + buildQuery(options.params), init);
  if (!response.ok) {
    throw new ApiError(response.status, await readMessage(response));
  }
  return parseBody<T>(response);
}
