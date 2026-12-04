/** Version metadata is repeated on every CSV row. IDs stay strings to preserve BIGINT precision. */
export function developmentFromCsv(input:string):Record<string,unknown>{
 if(input.length>1_000_000)throw new Error('CSV 最大 1 MB')
 const rows:string[][]=[];let row:string[]=[],cell='',quoted=false,closed=false
 const text=input.replace(/^\uFEFF/,'')
 for(let i=0;i<text.length;i++){const c=text[i]!;if(quoted){if(c==='"'){if(text[i+1]==='"'){cell+='"';i++}else{quoted=false;closed=true}}else cell+=c;continue}if(c===','||c==='\n'||c==='\r'){row.push(cell);cell='';closed=false;if(c!==','){if(row.some(v=>v!==''))rows.push(row);row=[];if(c==='\r'&&text[i+1]==='\n')i++}continue}if(closed)throw new Error('引号后存在非分隔字符');if(c==='"'){if(cell)throw new Error('引号必须位于字段开头');quoted=true}else cell+=c}
 if(quoted)throw new Error('引号未闭合');row.push(cell);if(row.some(v=>v!==''))rows.push(row)
 if(rows.length<2||rows.length>501)throw new Error('CSV 需要表头及 1–500 个条目')
 const metadata=['standardCode','standardName','organization','version','sourceName','sourceUrl','licenseNote','effectiveDate']
 const fields=['milestoneCode','domainId','nameCn','nameEn','description','applicableAgeMinMonths','applicableAgeMaxMonths','sortOrder']
 const header=rows.shift()!.map(v=>v.trim());if(new Set(header).size!==header.length||header.some(v=>![...metadata,...fields].includes(v)))throw new Error('表头重复或包含未知列')
 for(const k of [...metadata,...fields])if(!header.includes(k))throw new Error('缺少列：'+k)
 const records=rows.map(values=>{if(values.length!==header.length)throw new Error('列数不匹配');return Object.fromEntries(header.map((k,i)=>[k,values[i]!.trim()])) as Record<string,string>}),first=records[0]!
 for(const k of metadata)if(records.some(r=>r[k]!==first[k]))throw new Error('单次导入不能混用来源或版本')
 const integer=(v:string|undefined,max:number)=>{if(!v||!/^\d+$/.test(v)||!Number.isSafeInteger(Number(v))||Number(v)>max)throw new Error('年龄或排序必须是范围内整数');return Number(v)}
 return {...Object.fromEntries(metadata.map(k=>[k,first[k]||null])),sourceVerified:false,milestones:records.map(r=>{if(!/^[1-9]\d*$/.test(r.domainId!))throw new Error('domainId 必须是已有领域 ID');const min=integer(r.applicableAgeMinMonths,216),max=integer(r.applicableAgeMaxMonths,216);if(max<min)throw new Error('年龄范围倒置');return {milestoneCode:r.milestoneCode,domainId:r.domainId,nameCn:r.nameCn,nameEn:r.nameEn||null,description:r.description||null,applicableAgeMinMonths:min,applicableAgeMaxMonths:max,sortOrder:integer(r.sortOrder,2147483647)}})}
}
