package com.itxinfei.xfim.framework.config;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.sql.DataSource;
import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.core.injector.DefaultSqlInjector;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.util.StringUtils;

/**
 * MyBatis-Plus 配置
 *
 * <p>统一 ORM：由 MP 接管 SqlSessionFactory，原生 XML Mapper 与 IM 的 BaseMapper 共用一套。
 * 显式声明 {@link MybatisSqlSessionFactoryBean} 以兼容基座既有的 typeAliases/mapperLocations/configLocation 约定，
 * 并通过 {@link GlobalConfig} 启用 BaseMapper 内置方法注入。
 *
 * @author itxinfei
 */
@Configuration
public class MybatisPlusConfig
{
    @Autowired
    private Environment env;

    /**
     * MP 全局配置：启用 SqlInjector（BaseMapper 内置方法）
     */
    @Bean
    public GlobalConfig globalConfig()
    {
        GlobalConfig globalConfig = new GlobalConfig();
        globalConfig.setDbConfig(new GlobalConfig.DbConfig());
        globalConfig.setSqlInjector(new DefaultSqlInjector());
        return globalConfig;
    }

    /**
     * MP 分页插件
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor()
    {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }

    /**
     * SqlSessionFactory：MP 实现，接管原生 MyBatis 配置
     */
    @Bean
    public MybatisSqlSessionFactoryBean sqlSessionFactory(DataSource dataSource,
            GlobalConfig globalConfig, MybatisPlusInterceptor interceptor) throws Exception
    {
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setGlobalConfig(globalConfig);
        factory.setPlugins(interceptor);

        String typeAliasesPackage = env.getProperty("mybatis-plus.type-aliases-package");
        if (StringUtils.hasText(typeAliasesPackage))
        {
            factory.setTypeAliasesPackage(typeAliasesPackage);
        }

        String mapperLocations = env.getProperty("mybatis-plus.mapper-locations");
        if (StringUtils.hasText(mapperLocations))
        {
            factory.setMapperLocations(resolveMapperLocations(StringUtils.commaDelimitedListToStringArray(mapperLocations)));
        }

        String configLocation = env.getProperty("mybatis-plus.config-location");
        if (StringUtils.hasText(configLocation))
        {
            factory.setConfigLocation(new DefaultResourceLoader().getResource(configLocation));
        }
        return factory;
    }

    /**
     * 解析 mapper XML 位置（支持 classpath* 通配）
     */
    private Resource[] resolveMapperLocations(String[] mapperLocations)
    {
        ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        List<Resource> resources = new ArrayList<>();
        for (String mapperLocation : mapperLocations)
        {
            try
            {
                resources.addAll(Arrays.asList(resolver.getResources(mapperLocation)));
            }
            catch (IOException e)
            {
                // 忽略无匹配的路径
            }
        }
        return resources.toArray(new Resource[0]);
    }
}
