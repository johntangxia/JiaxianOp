import { LLM_PROVIDER_PRESETS, type LlmProviderId } from './types';

export interface LlmCallMessage {
  role: 'system' | 'user' | 'assistant';
  content: string;
}

export interface LlmCallResult {
  ok: boolean;
  text?: string;
  engineLabel: string;
  error?: string;
}

export function getProviderPreset(id: LlmProviderId) {
  return LLM_PROVIDER_PRESETS.find((p) => p.id === id) ?? LLM_PROVIDER_PRESETS[0];
}

/**
 * OpenAI-compatible chat completion client supporting DeepSeek, MiniMax, Qwen,
 * and Kimi. The system pre-fills Base URL and model options so users only enter
 * their API Key. Falls back transparently when offline or on CORS/key failure.
 */
export async function callXiaoJiaLlm(params: {
  providerId: LlmProviderId;
  model: string;
  apiKey: string;
  systemPrompt: string;
  messages: LlmCallMessage[];
  signal?: AbortSignal;
}): Promise<LlmCallResult> {
  const preset = getProviderPreset(params.providerId);
  if (!preset.requiresKey || params.providerId === 'offline') {
    return { ok: false, engineLabel: preset.name, error: 'offline_mode' };
  }

  const key = params.apiKey.trim();
  if (!key) {
    return {
      ok: false,
      engineLabel: `${preset.name}（未填写 Key）`,
      error: '请先在「大脑 · 模型引擎」中填入 API Key',
    };
  }

  const endpoint = `${preset.baseUrl.replace(/\/$/, '')}/chat/completions`;
  const model = params.model || preset.defaultModel;

  const controller = new AbortController();
  const timer = globalThis.setTimeout(() => controller.abort(), 28000);

  try {
    const res = await fetch(endpoint, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${key}`,
      },
      body: JSON.stringify({
        model,
        temperature: 0.45,
        messages: [
          { role: 'system', content: params.systemPrompt },
          ...params.messages.slice(-8),
        ],
      }),
      signal: params.signal ?? controller.signal,
    });

    if (!res.ok) {
      const bodyText = await res.text().catch(() => '');
      return {
        ok: false,
        engineLabel: `${preset.name} · ${model}`,
        error: `HTTP ${res.status}${bodyText ? `: ${bodyText.slice(0, 100)}` : ''}`,
      };
    }

    const data = (await res.json()) as {
      choices?: Array<{ message?: { content?: string } }>;
    };
    const content = data.choices?.[0]?.message?.content?.trim();
    if (!content) {
      return {
        ok: false,
        engineLabel: `${preset.name} · ${model}`,
        error: '模型返回内容为空',
      };
    }

    return {
      ok: true,
      text: content,
      engineLabel: `${preset.name} · ${model}`,
    };
  } catch (err) {
    const msg = err instanceof Error ? err.message : String(err);
    return {
      ok: false,
      engineLabel: `${preset.name} · ${model}`,
      error: `网络或跨域受限（${msg.slice(0, 80)}），已自动切回内置离线引擎`,
    };
  } finally {
    globalThis.clearTimeout(timer);
  }
}
