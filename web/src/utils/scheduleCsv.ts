const metadata=['standardCode','standardName','countryCode','regionCode','version','sourceName','sourceUrl','effectiveFrom','effectiveTo']
const fields=['vaccineId','doseNumber','recommendedAgeMinDays','recommendedAgeMaxDays','recommendedIntervalDays','isRequired','notes','sortOrder']

/** CSV is an input format only; publication still uses the validated, atomic JSON API. */
export function scheduleFromCsv(input:string):Record<string,unknown> {
  if(input.length>1_000_000)throw new Error('CSV 最大 1 MB')
  const rows:string[][]=[];let row:string[]=[],cell='',quoted=false,closed=false
  const text=input.replace(/^\uFEFF/,'')
  for(let i=0;i<text.length;i++) {
    const c=text[i]!
    if(quoted){if(c==='"'){if(text[i+1]==='"'){cell+='"';i++}else{quoted=false;closed=true}}else cell+=c;continue}
    if(c===','||c==='\n'||c==='\r') {
      row.push(cell);cell='';closed=false
      if(c!==','){if(row.some(v=>v!==''))rows.push(row);row=[];if(c==='\r'&&text[i+1]==='\n')i++}
      continue
    }
    if(closed)throw new Error('CSV 引号闭合后只能是分隔符')
    if(c==='"'){if(cell)throw new Error('CSV 引号必须从字段开头开始');quoted=true}else cell+=c
  }
  if(quoted)throw new Error('CSV 引号未闭合')
  row.push(cell);if(row.some(v=>v!==''))rows.push(row)
  if(rows.length<2||rows.length>501)throw new Error('CSV 必须包含表头和 1–500 条剂次')
  const header=rows.shift()!.map(s=>s.trim())
  if(new Set(header).size!==header.length||header.some(h=>![...metadata,...fields].includes(h)))throw new Error('CSV 表头重复或包含未知列')
  for(const key of [...metadata,...fields])if(!header.includes(key))throw new Error('CSV 缺少列：'+key)
  const records=rows.map(values=>{
    if(values.length!==header.length)throw new Error('CSV 列数不匹配')
    return Object.fromEntries(header.map((key,i)=>[key,values[i]!.trim()])) as Record<string,string>
  })
  const first=records[0]!
  for(const key of metadata){if(!['regionCode','effectiveTo'].includes(key)&&!first[key])throw new Error('标准必填项缺失：'+key);if(records.some(r=>r[key]!==first[key]))throw new Error('同一 CSV 不能混用标准、来源、地区或版本')}
  const integer=(value:string|undefined,required=false)=>{if(!value){if(required)throw new Error('剂次必填整数缺失');return null}if(!/^\d+$/.test(value)||!Number.isSafeInteger(Number(value)))throw new Error('剂次整数无效');return Number(value)}
  return {...Object.fromEntries(metadata.map(key=>[key,first[key]||null])),entries:records.map(r=>{
    if(!/^[1-9]\d*$/.test(r.vaccineId!))throw new Error('vaccineId 必须是已有疫苗的整数 ID')
    if(!['true','false'].includes(r.isRequired!))throw new Error('isRequired 必须显式为 true 或 false')
    return {vaccineId:r.vaccineId,doseNumber:integer(r.doseNumber,true),recommendedAgeMinDays:integer(r.recommendedAgeMinDays),recommendedAgeMaxDays:integer(r.recommendedAgeMaxDays),recommendedIntervalDays:integer(r.recommendedIntervalDays),isRequired:r.isRequired==='true',notes:r.notes||null,sortOrder:integer(r.sortOrder,true)}
  })}
}
