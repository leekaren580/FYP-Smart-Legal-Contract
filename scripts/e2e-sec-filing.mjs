const SEC_URL = process.env.SEC_URL || 'https://www.sec.gov/Archives/edgar/data/1782309/000149315225000999/form6-k.htm'
const USER_AGENT =
  process.env.SEC_USER_AGENT || 'smart-contract-automation/1.0 (contact: test@example.com)'

async function postJson(url, payload) {
  const res = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const json = await res.json().catch(() => null)
  return { res, json }
}

async function main() {
  const backendUrl = process.env.BACKEND_URL || 'http://localhost:8001'
  const webUrl = process.env.WEB_URL || 'http://localhost:3000'

  const { res: trRes, json: trJson } = await postJson(`${backendUrl}/api/contracts/translate-url`, {
    url: SEC_URL,
    userAgent: USER_AGENT,
  })

  if (!trRes.ok || !trJson?.translation?.success) {
    throw new Error(
      `translate-url failed (HTTP ${trRes.status}): ${JSON.stringify(trJson, null, 2)}`
    )
  }

  const solidity = trJson.translation.solidity_code
  if (typeof solidity !== 'string' || !solidity.trim()) {
    throw new Error('translate-url returned empty solidity_code')
  }

  const { res: compRes, json: compJson } = await postJson(`${webUrl}/api/solidity/compile`, {
    sourceCode: solidity,
    fileName: 'SecFiling.sol',
  })

  const report = {
    sec_url: SEC_URL,
    translate_http: trRes.status,
    translate_contract: trJson.translation.contract_name,
    compile_http: compRes.status,
    compile_success: Boolean(compJson?.success),
    compile_errors: Array.isArray(compJson?.errors) ? compJson.errors.slice(0, 3) : [],
    bytecodeSize: compJson?.bytecodeSize ?? null,
  }

  console.log(JSON.stringify(report, null, 2))

  if (!compRes.ok || !compJson?.success) {
    process.exitCode = 2
  }
}

main().catch((e) => {
  console.error(e)
  process.exitCode = 1
})
