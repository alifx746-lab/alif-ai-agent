const MODEL = "gemini-2.5-flash";
export async function testGeminiKey(key){
  const response = await fetch(`https://generativelanguage.googleapis.com/v1beta/models/${MODEL}:generateContent?key=${encodeURIComponent(key)}`,{
    method:"POST",headers:{"Content-Type":"application/json"},
    body:JSON.stringify({contents:[{parts:[{text:"Reply with exactly: NEXORA Gemini connection successful."}]}],generationConfig:{maxOutputTokens:40,temperature:0}})
  });
  const data = await response.json().catch(()=>({}));
  if(!response.ok) throw new Error(data?.error?.message || `Gemini API error HTTP ${response.status}`);
  return data?.candidates?.[0]?.content?.parts?.map(p=>p.text||"").join("") || "API responded, but no text was returned.";
}
export async function askGemini(key,prompt){
  const response=await fetch(`https://generativelanguage.googleapis.com/v1beta/models/${MODEL}:generateContent?key=${encodeURIComponent(key)}`,{
    method:"POST",headers:{"Content-Type":"application/json"},
    body:JSON.stringify({systemInstruction:{parts:[{text:"You are NEXORA AI, a helpful assistant. Be accurate. Explain in Bangla when the user writes Bangla. Do not claim to have operated external services unless a connected backend confirms it."}]},contents:[{role:"user",parts:[{text:prompt}]}],generationConfig:{temperature:.5,maxOutputTokens:1200}})
  });
  const data=await response.json().catch(()=>({}));
  if(!response.ok) throw new Error(data?.error?.message || `Gemini API error HTTP ${response.status}`);
  return data?.candidates?.[0]?.content?.parts?.map(p=>p.text||"").join("") || "কোনো উত্তর পাওয়া যায়নি।";
}