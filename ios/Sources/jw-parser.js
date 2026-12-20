(function(root){
 'use strict';
 function weeks(text){
  let spec=text.split('[',1)[0].replace(/[（()）\s]/g,'').replace(/，/g,',');
  const suffix=spec.match(/^[^周]*周(单|双)周?$/);
  if(suffix){
   spec=spec.slice(0,spec.indexOf('周'));
   if(/[单双]$/.test(spec))throw Error('周次单双标记重复：'+text);
  }
  spec=spec.replace(/周全部|周/g,'');
  const result=new Set();
  for(const part of spec.split(',')){const m=part.match(/^(\d+)(?:-(\d+))?(单|双)?$/);if(!m)throw Error('无法识别周次：'+text);const a=+m[1],b=+(m[2]||m[1]);if(a<1||b>20||b<a)throw Error('当前版本支持第1—20周');const parity=m[3]||suffix?.[1];for(let w=a;w<=b;w++)if(!parity||(parity==='单'?w%2===1:w%2===0))result.add(w)}
  if(!result.size)throw Error('周次为空：'+text);
  return [...result].sort((a,b)=>a-b);
 }
 function validate(data){
  if(!data||data.format!=='gdcp-personal-timetable'||data.version!==1||data.semester!=='2026-2027-1'||!Array.isArray(data.courses)||!data.courses.length||data.courses.length>2000)throw Error('个人课表格式、学期或课程数量无效');
  const clean={format:data.format,version:1,semester:data.semester,courses:[]};
  for(const c of data.courses){if(typeof c.name!=='string'||!c.name.trim()||c.name.length>200||typeof c.teacher!=='string'||c.teacher.length>200||typeof c.position!=='string'||c.position.length>300||!Number.isInteger(c.day)||c.day<1||c.day>7||!Array.isArray(c.sections)||!c.sections.length||c.sections.length>12||c.sections.some((s,i)=>!Number.isInteger(s)||s<1||s>12||(i&&s!==c.sections[i-1]+1))||!Array.isArray(c.weeks)||!c.weeks.length||c.weeks.length>20||c.weeks.some(w=>!Number.isInteger(w)||w<1||w>20))throw Error('课程数据无效');clean.courses.push({name:c.name.trim(),teacher:c.teacher,position:c.position,day:c.day,sections:[...c.sections],weeks:[...new Set(c.weeks)].sort((a,b)=>a-b)})}
  return clean;
 }
 function homeCourses(doc,table){
  const selector=doc.querySelector('#week');if(selector&&selector.value!=='all')throw Error('请切换首页右上角教学周为“全部”，再导入');
  const all=[];
  for(const detail of table.querySelectorAll('.item-box')){
   for(const heading of [...detail.children].filter(e=>e.tagName==='P')){
    const info=heading.nextElementSibling,place=info?.nextElementSibling;
    if(!info?.classList.contains('tch-name')||!place)throw Error('首页课程详情不完整');
    const values=[...info.querySelectorAll('span')].map(s=>s.textContent.trim());
    const range=values.find(s=>/^\d{1,2}\s*[~～-]\s*\d{1,2}\s*节$/.test(s))?.match(/^(\d+)\s*[~～-]\s*(\d+)\s*节$/);
    const where=[...place.children].filter(e=>e.tagName==='SPAN'),when=where[1]?.textContent.trim();
    const wm=when?.match(/^第\s*([\d,，\-\s]+)\s*周(?:\s*[（(]\s*(全部|单|双|单周|双周)\s*[）)])?\s*星期([一二三四五六日天])/);
    const day=heading.closest('td')?.cellIndex;
    if(!range||!wm||day<1||day>7||('一二三四五六日'.indexOf(wm[3].replace('天','日'))+1)!==day)throw Error('无法识别首页节次、星期或周次');
    const first=+range[1],last=+range[2],parity=(wm[2]||'').startsWith('单')?'单':(wm[2]||'').startsWith('双')?'双':'';
    const ws=weeks(wm[1]).filter(w=>!parity||(parity==='单'?w%2===1:w%2===0));
    const position=(where[0]?.textContent.trim()||'').replace(/^(.+?)-\1-/, '$1-');
    all.push({name:heading.textContent.trim(),teacher:(values.find(s=>s.startsWith('教师：'))||'').replace(/^教师：/,''),position,day,sections:Array.from({length:last-first+1},(_,i)=>first+i),weeks:ws});
   }
  }
  return all;
 }
 function parse(doc){
  const table=doc.querySelector('#timetable');if(!table)throw Error('未找到个人课表，请先登录并打开“我的课表”的个人课表页面');
  const semester=doc.querySelector('#xnxq01id')||doc.querySelector('select[name="xnxq01id"]');if(semester&&semester.value!=='2026-2027-1')throw Error('请选择2026—2027第一学期');
  if(table.querySelector('tr')?.cells.length>10)throw Error('请使用个人课表，不能导入全校课表查询结果');
  const home=!!table.querySelector('.item-box .tch-name');
  const homeSemester=[...doc.querySelectorAll('select')].find(s=>/^\d{4}-\d{4}-\d$/.test(s.selectedOptions[0]?.textContent.trim()||''))?.selectedOptions[0]?.textContent.trim();
  if(homeSemester&&homeSemester!=='2026-2027-1')throw Error('请选择2026—2027第一学期');
  const all=home?homeCourses(doc,table):[];let errors=0;
  for(const block of table.querySelectorAll('.kbcontent')){
   const fonts=[...block.querySelectorAll('font')];const weekFonts=fonts.filter(f=>f.title?.includes('周次'));
   const namedCourse=f=>!f.title&&!f.getAttribute('name')&&f.textContent.trim();
   if((!weekFonts.length&&fonts.some(namedCourse))||fonts.filter(f=>f.title==='教师').length>weekFonts.length)throw Error('课程缺少周次，未导入任何数据');
   for(const wf of weekFonts){try{
    const start=fonts.indexOf(wf);const previous=fonts.slice(0,start);const lastWeek=previous.map(f=>f.title?.includes('周次')).lastIndexOf(true);const prefix=previous.slice(lastWeek+1);const named=prefix.filter(namedCourse);
    const name=named.map(f=>f.textContent.trim()).join('');if(!name)throw Error('缺少课程名称');
    const teacher=[...prefix].reverse().find(f=>f.title==='教师')?.textContent.trim()||'';
    const nextWeek=fonts.slice(start+1).findIndex(f=>f.title?.includes('周次'));const suffix=fonts.slice(start+1,nextWeek<0?undefined:start+1+nextWeek);
    const position=suffix.find(f=>f.title==='教室')?.textContent.trim()||'';
    const id=block.id.match(/-(\d)-[124]$/);if(!id)throw Error('无法确定星期');
    const range=wf.textContent.match(/\[(\d{1,2})-(\d{1,2})节\]/);if(!range)throw Error('无法确定节次');const a=+range[1],b=+range[2];
    all.push({name,teacher,position,day:+id[1],sections:Array.from({length:b-a+1},(_,i)=>a+i),weeks:weeks(wf.textContent)});
   }catch(e){errors++}}
  }
  if(errors)throw Error('有'+errors+'条课程无法解析，未导入任何数据');
  const merged=new Map();for(const c of all){const key=JSON.stringify([c.name,c.teacher,c.position,c.day,c.sections]);if(merged.has(key))merged.get(key).weeks=[...new Set([...merged.get(key).weeks,...c.weeks])].sort((a,b)=>a-b);else merged.set(key,c)}
  return validate({format:'gdcp-personal-timetable',version:1,semester:'2026-2027-1',courses:[...merged.values()]});
 }
 function find(doc){try{return parse(doc)}catch(original){for(const frame of doc.querySelectorAll('iframe,frame')){try{if(frame.contentDocument)return find(frame.contentDocument)}catch{}}throw original}}
 function homeDocument(doc){if(doc.querySelector('#week'))return doc;for(const frame of doc.querySelectorAll('iframe,frame')){try{const found=frame.contentDocument&&homeDocument(frame.contentDocument);if(found)return found}catch{}}return null}
 async function collect(doc){
  const home=homeDocument(doc);if(!home)return find(doc);
  if(home.querySelector('#week').value==='all')return parse(home);
  const term=[...home.querySelectorAll('select')].map(s=>s.selectedOptions[0]?.textContent.trim()).find(s=>/^\d{4}-\d{4}-\d$/.test(s||''));
  if(term!=='2026-2027-1')throw Error('请选择2026—2027第一学期');
  const mode=home.querySelector('[name="kbjcmsid"].layui-this')?.getAttribute('data-value');if(!mode)throw Error('未识别首页节次模式，请手动选择“全部”后重试');
  const url=new URL('/jsxsd/framework/mainV_index_loadkb.htmlx',home.location.href);url.search=new URLSearchParams({rq:'all',sjmsValue:mode,xnxqid:term,xswk:'false'}).toString();
  const response=await home.defaultView.fetch(url.href,{credentials:'same-origin'});if(!response.ok)throw Error('全部周课表读取失败');
  const bytes=await response.arrayBuffer(),text=new TextDecoder(/gb/i.test(response.headers.get('content-type')||'')?'gb18030':'utf-8').decode(bytes);
  return parse(new DOMParser().parseFromString(text.replace(/\s(?:src|srcset|href)\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/gi,''),'text/html'));
 }
 root.GDCPParser={parse,find,collect,validate,weeks};
})(globalThis);
